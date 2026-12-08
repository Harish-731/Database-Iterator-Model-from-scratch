package ed.inf.adbs.lightdb;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract class representing an operator.
 * An operator represents an operation in the database query execution plan.
 */
public abstract class Operator {

    /**
     * Abstract method to get the next tuple from the operator.
     * @return Next tuple from the operator
     */
    public abstract Tuple getNextTuple();

    /**
     * Abstract method to reset the operator to its initial state.
     * Resets the state of the operator, allowing it to be used again from the beginning.
     */
    public abstract void reset();

    /**
     * Retrieves all resulting tuples from the operator and writes them to the output file.
     * Dumps all tuples produced by the operator into the output file.
     */
    public void dump() {
        try {
            Tuple tuple = getNextTuple();
            while (tuple != null) {
                tuple.dump(); // Write the tuple to the output file
                tuple = getNextTuple(); // Move to the next tuple
            }
        } catch (NullPointerException e) {
            // Handle any potential NullPointerException
            // This occurs when getNextTuple() returns null
            // No action needed as it indicates the end of tuples
        }
    }

    /**
     * Dumps tuples from the provided list to the output file.
     * Used in queries with ORDER BY clause to write the sorted result.
     * @param resultList List of tuples to be dumped
     */
    public void dump(List<Tuple> resultList) {
        for (Tuple tuple : resultList) {
            tuple.dump(); // Write each tuple to the output file
        }
    }

    /**
     * Retrieves all resulting tuples from the operator and stores them in a list.
     * Gets all tuples produced by the operator and returns them as a list.
     * @return List of resulting tuples
     */
    public List<Tuple> getQueryResult() {
        List<Tuple> resultList = new ArrayList<>();
        try {
            Tuple tuple = getNextTuple();
            while (tuple != null) {
                resultList.add(tuple); // Add each tuple to the result list
                tuple = getNextTuple(); // Move to the next tuple
            }
        } catch (NullPointerException e) {
            // Handle any potential NullPointerException
            // This occurs when getNextTuple() returns null
            // No action needed as it indicates the end of tuples
        }
        return resultList;
    }
}
