package ed.inf.adbs.lightdb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Operator that eliminates duplicate tuples from a list of sorted tuples.
 */
public class DuplicateEliminationOperator extends Operator {
    // List of tuples from which duplicates will be eliminated
    private List<Tuple> inputTuples;

    /**
     * Constructs a DuplicateEliminationOperator with the given sorted tuples.
     * @param sortedTuples list of sorted tuples
     */
    public DuplicateEliminationOperator(List<Tuple> sortedTuples) {
        inputTuples = sortedTuples;
    }

    /**
     * Eliminates duplicate tuples from the list of sorted tuples.
     * @return list of tuples with duplicates removed
     */
    public List<Tuple> getUniqueTuples() {
        List<Tuple> uniqueTuples = new ArrayList<>();
        // Add the first tuple to the list of unique tuples
        Tuple lastUniqueTuple = inputTuples.get(0);
        uniqueTuples.add(lastUniqueTuple);
        int uniqueTupleIndex = 0; // Index of the last unique tuple in the uniqueTuples list
        // Iterate through the sorted tuples starting from the second tuple
        for (int i = 1; i < inputTuples.size(); ++i) {
            Tuple currentTuple = inputTuples.get(i);
            lastUniqueTuple = uniqueTuples.get(uniqueTupleIndex);
            // Check if the current tuple is different from the last unique tuple
            if (!Arrays.toString(currentTuple.getValues()).equals(Arrays.toString(lastUniqueTuple.getValues()))) {
                uniqueTuples.add(currentTuple); // Add the current tuple to the list of unique tuples
                ++uniqueTupleIndex; // Increment the index of the last unique tuple
            }
        }
        // Update the inputTuples attribute with the list of unique tuples
        inputTuples = uniqueTuples;
        return inputTuples;
    }

    // Overrides methods inherited from the Operator class
    @Override
    public Tuple getNextTuple() {
        return null; // Not used
    }

    @Override
    public void reset() {
        // Not used
    }
}
