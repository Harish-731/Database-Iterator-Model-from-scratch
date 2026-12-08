package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.statement.select.OrderByElement;

import java.util.*;

/**
 * Class that represents the sort operator used for the ORDER BY clause.
 */
public class SortOperator extends Operator {
    // List of tuples to be sorted
    private List<Tuple> tuples;
    // List of positions of the attributes used in the ORDER BY clause
    private List<Integer> orderByPositions = new ArrayList<>();
    // Child operator
    private Operator childOperator;

    /**
     * Constructs a SortOperator with the specified child operator and ORDER BY attributes.
     * @param childOperator The child operator
     * @param orderByElements List of elements used in the ORDER BY clause
     */
    public SortOperator(Operator childOperator, List<OrderByElement> orderByElements) {
        this.childOperator = childOperator;
        tuples = this.childOperator.getQueryResult(); // Get the resulting tuples from the child operator
        List<String> tupleSchema = new ArrayList<>();
        if (!tuples.isEmpty()) {
            tupleSchema = tuples.get(0).getSchema(); // Get the schema of the resulting tuples
        }
        // Populate the list of order by positions
        if (orderByElements != null) {
            for (OrderByElement element : orderByElements) {
                this.orderByPositions.add(tupleSchema.indexOf(element.toString()));
            }
        } else {
            // If no ORDER BY clause specified, maintain the original order
            for (String element : tupleSchema) {
                this.orderByPositions.add(tupleSchema.indexOf(element));
            }
        }
        // Sort the tuples using TupleComparator
        Collections.sort(tuples, new TupleComparator());
    }

    /**
     * Inner class representing a TupleComparator to order the resulting tuples.
     */
    private class TupleComparator implements Comparator<Tuple> {
        @Override
        public int compare(Tuple tuple1, Tuple tuple2) {
            for (Integer position : orderByPositions) {
                long value1 = tuple1.getValuePos(position); // Get the value in position for tuple1
                long value2 = tuple2.getValuePos(position); // Get the value in position for tuple2
                int comparison = Long.compare(value1, value2); // Compare both values
                if (comparison != 0) {
                    return comparison; // Return the comparison result if they are not equal
                }
            }
            return 0; // Return 0 if tuples are equal based on all order by attributes
        }
    }

    /**
     * Gets the sorted tuples.
     * @return List of sorted tuples
     */
    public List<Tuple> getSortedTuples() {
        return tuples;
    }

    // Methods below are not used for SortOperator

    @Override
    public Tuple getNextTuple() {
        return null;
    }

    @Override
    public void reset() {
    }
}