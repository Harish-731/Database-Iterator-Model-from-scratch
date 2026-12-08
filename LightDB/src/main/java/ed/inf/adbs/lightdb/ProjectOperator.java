package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.statement.select.SelectItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a project operator used to select specific attributes. Used when SELECT clause is different from *
 */
public class ProjectOperator extends Operator {
    // Child operator from which tuples are obtained
    private Operator childOperator;
    // Attributes wanted in the select clause
    private List<SelectItem<?>> selectItems;

    /**
     * Constructs a ProjectOperator with the specified select items and child operator.
     * @param selectItems List of attributes wanted in the select clause
     * @param childOperator Child operator from which tuples are obtained
     */
    public ProjectOperator(List<SelectItem<?>> selectItems, Operator childOperator) {
        this.selectItems = selectItems;
        this.childOperator = childOperator;
    }

    /**
     * Retrieves the next tuple with only the desired attributes specified in the select clause.
     * @return Tuple with the desired attributes
     */
    @Override
    public Tuple getNextTuple() {
        Tuple originalTuple = childOperator.getNextTuple(); // Get the next tuple from the child operator
        List<Integer> attributePositions = new ArrayList<>(); // List to store positions of desired attributes in the tuple
        List<String> newTupleSchema = new ArrayList<>(); // List to store the new tuple's schema

        // Determine the positions of desired attributes in the original tuple and build the new tuple's schema
        for (SelectItem<?> selectItem : selectItems) {
            attributePositions.add(originalTuple.getAttributePosition(selectItem.toString())); // Store the position of the attribute
            newTupleSchema.add(selectItem.toString()); // Store the attribute name in the new tuple's schema
        }

        long[] newTupleValues;
        if (attributePositions.get(0).toString().equals("-1")) // Check if it's a select * query
            newTupleValues = originalTuple.getValues(); // If so, keep the original tuple's values
        else {
            newTupleValues = new long[selectItems.size()]; // Create a new array to hold values of selected attributes
            for (int i = 0; i < attributePositions.size(); ++i) {
                // Copy values of selected attributes to the new tuple
                newTupleValues[i] = originalTuple.getValuePos(attributePositions.get(i));
            }
        }

        // Create and return a new tuple with the desired attributes
        return new Tuple(newTupleValues, newTupleSchema);
    }

    /**
     * Calls the reset method of the child operator.
     */
    @Override
    public void reset() {
        childOperator.reset(); // Reset the child operator to its initial state
    }
}
