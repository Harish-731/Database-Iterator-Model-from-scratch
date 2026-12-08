package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.statement.select.GroupByElement;
import net.sf.jsqlparser.statement.select.SelectItem;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sum operator class
 * This class implements the SUM aggregate function for a given expression and/or group by clause.
 */
public class SumOperator extends Operator {
    // The child operator from which the tuples are obtained
    private Operator childOperator;

    // The group by element, if present in the query
    private GroupByElement groupByElement;

    // The expression on which the SUM is to be applied
    private SelectItem<?> sumExpression;

    // The sum result when there is no group by clause
    private Integer sumResultWithoutGroupBy;

    // The list of tuples obtained from the child operator
    private List<Tuple> tuples;

    // The list of expressions inside the SUM expression (in case of expressions like SUM(a*b*c))
    private String[] sumExpressionList;

    // A map to store the sum for each group by combination
    private Map<List<Object>, Integer> sumMap = new HashMap<>();

    // A set to store the distinct group by combinations when there is no sum expression
    private Set<List<Object>> groupByWithoutSum = new HashSet<>();

    // The schema for the output tuples
    private List<String> schema = new ArrayList<>();

    public SumOperator(Operator operator, GroupByElement groupBy, SelectItem<?> sumExpression) {
        // Initialize the child operator, group by element, and sum expression
        this.childOperator = operator;
        this.tuples = this.childOperator.getQueryResult();
        this.groupByElement = groupBy;
        this.sumExpression = sumExpression;

        // If there are no tuples, return immediately
        if (this.tuples.isEmpty()) return;
        List<String> tupleSchema = this.tuples.get(0).getSchema();

        // Process the group by expression
        List<Integer> groupByAttributeIndexList = new ArrayList<>();
        if (groupByElement != null) {
            String groupByExpression = groupByElement.getGroupByExpressionList().toString();
            if (groupByExpression.contains(",")) {
                // If the group by expression has multiple columns
                String[] split = groupByExpression.split("\\s*,\\s*");
                for (String column : split) {
                    groupByAttributeIndexList.add(tupleSchema.indexOf(column));
                    this.schema.add(column);
                }
            } else {
                // If the group by expression has a single column
                groupByAttributeIndexList.add(tupleSchema.indexOf(groupByExpression));
                this.schema.add(groupByExpression);
            }
        }

        // Process the sum expression
        if (sumExpression != null) {
            Pattern pattern = Pattern.compile("SUM\\((.*?)\\)");
            Matcher matcher = pattern.matcher(sumExpression.toString());
            if (matcher.find()) {
                String insideSum = matcher.group(1);
                if (insideSum.contains("*")) {
                    // If the sum expression involves multiplication of multiple columns/values
                    this.sumExpressionList = insideSum.split("\\s*\\*\\s*");
                } else {
                    // If the sum expression involves a single column/value
                    this.sumExpressionList = new String[]{insideSum};
                }
            }
            this.schema.add("sum");
        }

        // Compute the sum based on the presence of group by and sum expressions
        if (groupByElement != null && sumExpression != null) {
            // If both group by and sum expressions are present
            for (Tuple tuple : this.tuples) {
                Integer sumAttributeValue = processSumExpression(tuple, this.sumExpressionList);
                List<Object> groupByAttributeValue = new ArrayList<>();
                for (Integer attributeIndex : groupByAttributeIndexList) {
                    groupByAttributeValue.add(tuple.getValuePos(attributeIndex));
                }
                this.sumMap.put(groupByAttributeValue, this.sumMap.getOrDefault(groupByAttributeValue, 0) + sumAttributeValue);
            }
        } else if (groupByElement != null) {
            // If only group by expression is present
            for (Tuple tuple : this.tuples) {
                List<Object> groupByAttributeValue = new ArrayList<>();
                for (Integer attributeIndex : groupByAttributeIndexList) {
                    groupByAttributeValue.add(tuple.getValuePos(attributeIndex));
                }
                this.groupByWithoutSum.add(groupByAttributeValue);
            }
        } else if (sumExpression != null) {
            // If only sum expression is present
            this.sumResultWithoutGroupBy = 0;
            for (Tuple tuple : this.tuples) {
                Integer sumAttributeValue = processSumExpression(tuple, this.sumExpressionList);
                this.sumResultWithoutGroupBy += sumAttributeValue;
            }
        }
    }

    /**
     * This method processes the sum expression for a given tuple.
     * It handles cases where the expression involves a single column/value
     * or a multiplication of multiple columns/values.
     *
     * @param tuple The tuple for which the sum expression is to be evaluated
     * @param sumExpressionList The list of expressions inside the SUM expression
     * @return The result of the sum expression for the given tuple
     */
    private Integer processSumExpression(Tuple tuple, String[] sumExpressionList) {
        int result;
        if (sumExpressionList.length == 1) {
            // If the sum expression involves a single column/value
            if (sumExpressionList[0].contains(".")) {
                // If the expression refers to a column
                int index = tuple.getAttributePosition(sumExpressionList[0]);
                Object value = tuple.getValuePos(index);
                if (value instanceof Integer)
                    result = (Integer) value;
                else
                    result = Integer.parseInt(value.toString());
            } else {
                // If the expression is a constant value
                result = Integer.parseInt(sumExpressionList[0]);
            }
        } else {
            // If the sum expression involves multiplication of multiple columns/values
            int localSum = 1;
            for (String s : sumExpressionList) {
                if (s.contains(".")) {
                    // If the expression refers to a column
                    int index = tuple.getAttributePosition(s);
                    Object value = tuple.getValuePos(index);
                    if (value instanceof Integer)
                        localSum *= (Integer) value;
                    else
                        localSum *= Integer.parseInt(value.toString());
                    this.schema.add(s);
                } else {
                    // If the expression is a constant value
                    localSum *= Integer.parseInt(s);
                }
            }
            result = localSum;
        }
        return result;
    }

    /**
     * This method returns the result of the SUM operator as a list of tuples.
     *
     * @return The list of tuples representing the result of the SUM operator
     */
    public List<Tuple> getResults() {
        List<Tuple> results = new ArrayList<>();
        if (this.sumExpression != null && this.groupByElement != null) {
            // If both group by and sum expressions are present
            for (Map.Entry<List<Object>, Integer> entry : sumMap.entrySet()) {
                List<Object> values = new ArrayList<>(entry.getKey());
                long[] tupleValues = new long[values.size() + 1];
                for (int i = 0; i < values.size(); i++) {
                    Object value = values.get(i);
                    if (value instanceof Integer)
                        tupleValues[i] = (Integer) value;
                    else
                        tupleValues[i] = Integer.parseInt(value.toString());
                }
                tupleValues[values.size()] = entry.getValue();
                results.add(new Tuple(tupleValues, this.schema));
            }
        } else if (this.sumExpression != null && this.sumResultWithoutGroupBy != null) {
            // If only sum expression is present
            results.add(new Tuple(new long[]{this.sumResultWithoutGroupBy}, this.schema));
        } else if (this.groupByElement != null) {
            // If only group by expression is present
            for (List<Object> entry : this.groupByWithoutSum) {
                long[] tupleValues = new long[entry.size()];
                for (int i = 0; i < entry.size(); i++) {
                    Object value = entry.get(i);
                    if (value instanceof Integer)
                        tupleValues[i] = (Integer) value;
                    else
                        tupleValues[i] = Integer.parseInt(value.toString());
                }
                results.add(new Tuple(tupleValues, this.schema));
            }
        }
        return results;
    }

    /**
     * This method returns the next tuple from the result of the SUM operator.
     * However, this method is not implemented for the SumOperator class.
     *
     * @return Always returns null
     */
    @Override
    public Tuple getNextTuple() {
        return null;
    }

    /**
     * This method resets the state of the SumOperator.
     * However, this method is not implemented for the SumOperator class.
     */
    @Override
    public void reset() {
    }
}