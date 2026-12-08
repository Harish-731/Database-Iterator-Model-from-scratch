package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.*;
import net.sf.jsqlparser.statement.select.GroupByElement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Class that represents the SELECT statement and is responsible for generating the query plan and executing it.
 */
public class SelectStatement {
    // List of selected attributes
    private List<SelectItem<?>> selectedAttributes;
    // DISTINCT clause
    private Distinct distinctClause;
    // List of tables involved in the query
    private List<String> schema;
    // WHERE clause expression
    private Expression whereClause;
    // HashMap to store selection conditions (e.g., column op value or value op value) for each table
    private static HashMap<String, Expression> selectionConditions = new HashMap<>();
    // HashMap to store join conditions (e.g., column op column) for each table
    private HashMap<String, Expression> joinConditions = new HashMap<>();
    // List of ORDER BY elements
    private List<OrderByElement> orderByElements;
    // PlainSelect object representing the main body of the SELECT statement
    private PlainSelect statementBody;
    // GROUP BY elements
    private GroupByElement groupBy;
    // List of selected sum attributes
    private SelectItem<?> sumExpression;

    /**
     * Constructor for SelectStatement class
     * @param statement The SELECT statement to be processed
     */
    public SelectStatement(Statement statement) {
        Select select = (Select) statement;
        statementBody = (PlainSelect) select.getSelectBody();
        selectedAttributes = statementBody.getSelectItems();
        distinctClause = statementBody.getDistinct();
        orderByElements = statementBody.getOrderByElements();
        groupBy = statementBody.getGroupBy();

        // Initialize HashMap to store table aliases
        HashMap<String, String> tableAliases = new HashMap<>();
        schema = new ArrayList<>();

        // Process FROM clause
        FromItem fromItem = statementBody.getFromItem();
        Alias fromAlias = fromItem.getAlias();
        if (fromAlias != null) { // If the query uses aliases
            String[] splitFromItem = fromItem.toString().split("\\s+");
            tableAliases.put(fromAlias.getName(), splitFromItem[0]); // Store the corresponding table relation
            schema.add(fromAlias.getName()); // Add the alias to the list of involved tables
        } else {
            schema.add(fromItem.toString()); // Add the table name to the list of involved tables
        }

        // Process JOIN clauses
        List<Join> joins = statementBody.getJoins();
        if (joins != null) { // If there are JOIN clauses
            for (Join join : joins) {
                FromItem joinedItem = join.getRightItem(); // Get the joined table
                Alias joinAlias = joinedItem.getAlias();
                if (joinAlias != null) { // If the query uses aliases for the joined table
                    String[] splitJoinedItem = joinedItem.toString().split("\\s+");
                    tableAliases.put(joinAlias.getName(), splitJoinedItem[0]); // Store the corresponding table relation
                    schema.add(joinAlias.getName()); // Add the alias to the list of involved tables
                } else {
                    schema.add(joinedItem.toString()); // Add the joined table name to the list of involved tables
                }
            }
        }

        DatabaseCatalog.setTableAliases(tableAliases); // Set the table aliases in the DatabaseCatalog

        // Initialize auxiliary HashMaps to store selection and join conditions for each table
        HashMap<String, List<Expression>> auxSelectionConds = new HashMap<>();
        HashMap<String, List<Expression>> auxJoinConds = new HashMap<>();
        for (String table : schema) {
            auxSelectionConds.put(table, new ArrayList<>());
            auxJoinConds.put(table, new ArrayList<>());
        }

        whereClause = statementBody.getWhere();
        List<Expression> allExpressionsWhere = new ArrayList<>();
        if (whereClause != null) allExpressionsWhere = splitExpressions(); // Split the expressions in the WHERE clause

        // Categorize the expressions in the WHERE clause as selection or join conditions
        for (Expression expression : allExpressionsWhere) {
            List<String> tablesInExpression = getTablesFromExpression(expression); // Get the tables involved in the expression
            int lastTablePosition = getLastTablePosition(tablesInExpression);
            String tableName = schema.get(lastTablePosition); // Table to which the expression will be added
            if (tablesInExpression.size() < 2) { // If the expression involves only one table, it's a selection condition
                auxSelectionConds.get(tableName).add(expression);
            } else { // If the expression involves multiple tables, it's a join condition
                auxJoinConds.get(tableName).add(expression);
            }
        }

        // Create the final selection and join conditions for each table
        for (String table : schema) {
            // Create an expression with all separate selection conditions involving the table and add it to selectionConditions
            selectionConditions.put(table, joinExpressions(auxSelectionConds.get(table)));
            // Create an expression with all separate join conditions involving the table and add it to joinConditions
            joinConditions.put(table, joinExpressions(auxJoinConds.get(table)));
        }
        String lastSelectItem=this.selectedAttributes.get(this.selectedAttributes.size()-1).toString();
        if(lastSelectItem.contains("SUM")){
            this.sumExpression=this.selectedAttributes.get(this.selectedAttributes.size()-1);
        }
    }

    /**
     * Splits the WHERE clause into individual expressions
     * @return List of expressions in the WHERE clause
     */
    private List<Expression> splitExpressions() {
        List<Expression> expressions = new ArrayList<>();
        Expression auxExpression = whereClause;
        while (auxExpression instanceof AndExpression) { // For every AND expression
            AndExpression andExpression = (AndExpression) auxExpression;
            expressions.add(andExpression.getRightExpression()); // Add the right expression to the list
            auxExpression = andExpression.getLeftExpression(); // Update auxExpression with the left part of the expression
        }
        expressions.add(auxExpression); // Add the last expression left

        return expressions;
    }

    /**
     * Returns a list of tables involved in a given expression
     * @param expression The expression to analyze
     * @return List of tables involved in the expression
     */
    private List<String> getTablesFromExpression(Expression expression) {
        List<String> involvedTables = new ArrayList<>();
        String[] splitExpression = expression.toString().split("\\s+");
        if (splitExpression[0].contains(".")) // If it contains ".", it's a column reference (else it's an integer)
            involvedTables.add(splitExpression[0]);
        if (splitExpression[2].contains(".")) // If it contains ".", it's a column reference (else it's an integer)
            involvedTables.add(splitExpression[2]);
        if (involvedTables.size() == 2 && involvedTables.get(0).equals(involvedTables.get(1))) // If it's a self-join, remove one table
            involvedTables.remove(1);

        return involvedTables;
    }

    /**
     * Joins the expressions in a list with an AND operator
     * @param expressions List of expressions to join
     * @return Expression containing all expressions joined with AND
     */
    private Expression joinExpressions(List<Expression> expressions) {
        if (expressions.isEmpty()) return null; // If the table does not have any attribute in the WHERE clause

        Expression joinedExpression = expressions.get(0); // Get the first expression
        for (int i = 1; i < expressions.size(); ++i) {
            // Create an AND expression by joining the current expression with the next one in the list
            joinedExpression = new AndExpression(joinedExpression, expressions.get(i));
        }
        return joinedExpression;
    }

    /**
     * Returns the position of the last table in the list of involved tables
     * @param tablesInExpression Tables involved in an expression
     * @return Position of the last table in the list of involved tables
     */
    private int getLastTablePosition(List<String> tablesInExpression) {
        int lastPosition = 0;
        for (String table : tablesInExpression) {
            String[] splitExpression = table.split("\\.");
            int tablePosition = schema.indexOf(splitExpression[0]); // Get the position of the table in the list of involved tables
            if (tablePosition > lastPosition) lastPosition = tablePosition; // If the position of the current table is higher, update lastPosition
        }
        return lastPosition;
    }

    /**
     * Generates the operator tree and executes the query
     */
    public void generateQueryPlan() {
        Operator root = new ScanOperator(schema.get(0)); // Create a ScanOperator for the first table
        Expression selectionCondition = selectionConditions.get(schema.get(0));
        boolean requireSort = false; // Flag to indicate whether sorting is required
        if (selectionCondition != null) { // If the table is involved in a selection condition
            root = new SelectOperator((ScanOperator) root, selectionCondition); // Create a SelectOperator for the table
        }

        for (int i = 1; i < schema.size(); ++i) { // For the remaining tables (if any)
            String table = schema.get(i); // Get the table name
            Operator scanOperator = new ScanOperator(table); // Create a ScanOperator for the table
            selectionCondition = selectionConditions.get(table);
            if (selectionCondition != null) { // If the table is involved in a selection condition
                scanOperator = new SelectOperator((ScanOperator) scanOperator, selectionCondition); // Create a SelectOperator for the table
            }
            Expression joinCondition = joinConditions.get(table); // Get the join condition for the table (may be empty for Cartesian product)
            root = new JoinOperator(root, scanOperator, joinCondition); // Create a JoinOperator with the current root and the new operator
        }

        /*
        * Example call for GROUP BY with AGGREGATION function clause.
         */

/*
        if(this.groupBy!=null || this.sumExpression!=null){
            root=new SumOperator(root, groupBy, sumExpression);
            -->Should call a project operator here.

            if(orderByElements!=null || distinctClause!=null) {
                root=new SortOperator(((ProjectOperator) root), orderByElements);
                if(distinctClause!=null){

                //eliminate duplicates in sorted tuples if query has order by and distinct

                    root=new DuplicateEliminationOperator(((SortOperator) root).getSortedTuples());
                    root.dump(((DuplicateEliminationOperator) root).getUniqueTuples());
                } else{

                //return the sorted tuples if query has order by without distinct

                    root.dump(((SortOperator) root).getSortedTuples());
                }
            } else{
                root.dump( ((ProjectOperator) root).getQueryResult());
            }
            return;
        }
*/

        if (!selectedAttributes.toString().equals("[*]")) { // If we only want some attributes
            root = new ProjectOperator(selectedAttributes, root); // Create a ProjectOperator
        }

        /*
           SUM still under implementation
         */

        //ONLY GROUP BY without SUM. Utilizing already available operators.
        List<String> sumExpressions = new ArrayList<>();
        List<SelectItem<?>> selectItems = statementBody.getSelectItems();
        for (SelectItem selectItem : selectItems) {
            Expression expression = selectItem.getExpression();

            if (expression instanceof Function) {
                Function function = (Function) expression;
                if (function.getName().equalsIgnoreCase("SUM")) {
                    // Found a SUM expression
                    sumExpressions.add(function.toString());
                }
            }
        }

        if (statementBody.getGroupBy() != null && sumExpressions.isEmpty()) { //if we have an group by clause without aggregation in the query
            root = new SortOperator(root, orderByElements); //create a sort operator
            //if we also have a group by clause
            //create a duplicate elimination operator with the resulting sorted tuples
            root = new DuplicateEliminationOperator(((SortOperator) root).getSortedTuples());
            // Dump the resulting grouped tuples
            root.dump(((DuplicateEliminationOperator) root).getUniqueTuples());
        }

        if (orderByElements != null) { // If there is an ORDER BY clause
            root = new SortOperator(root, orderByElements); // Create a SortOperator
            if (distinctClause != null ) { // If there is a DISTINCT clause
                // Create a DuplicateEliminationOperator with the sorted tuples
                root = new DuplicateEliminationOperator(((SortOperator) root).getSortedTuples());
                // Dump the resulting unique tuples
                root.dump(((DuplicateEliminationOperator) root).getUniqueTuples());
            } else { // If there is no DISTINCT
                // Dump the resulting sorted tuples
                root.dump(((SortOperator) root).getSortedTuples());
            }
        } else { // If there is no ORDER BY clause
            if (distinctClause != null) { // If there is a DISTINCT clause
                root = new SortOperator(root, orderByElements); // Sort the tuples anyway
                // Create a DuplicateEliminationOperator with the sorted tuples
                root = new DuplicateEliminationOperator(((SortOperator) root).getSortedTuples());
                // Dump the resulting unique tuples
                root.dump(((DuplicateEliminationOperator) root).getUniqueTuples());
            } else { // If there is no ORDER BY or DISTINCT clause
                root.dump(); // Use the "basic" dump method to write the resulting tuples
            }
        }
    }




    /**
     * Returns the selection condition for a given table
     * @param table Table name
     * @return Selection condition expression involving the table
     */
    public static Expression getConditionTable(String table) {
        return selectionConditions.get(table);
    }
}