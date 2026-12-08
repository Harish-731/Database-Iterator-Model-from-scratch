package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;

/**
 * Represents a join operator which performs a join operation between two tables.
 */
public class JoinOperator extends Operator {
    // Operators representing the tables to be joined
    private Operator outerOperator; // Operator for the outer table
    private Operator innerOperator; // Operator for the inner table
    // Join condition expression
    private Expression joinExpression; // Expression representing the join condition
    // Tuples from each table
    private Tuple outerTuple; // Current tuple from the outer table
    private Tuple innerTuple; // Current tuple from the inner table

    /**
     * Constructs a JoinOperator with the given operators and join condition.
     * Initializes the join operation by fetching the first tuples from each table.
     * @param outerOperator Operator representing the outer table
     * @param innerOperator Operator representing the inner table
     * @param joinExpression Expression representing the join condition
     */
    public JoinOperator(Operator outerOperator, Operator innerOperator, Expression joinExpression) {
        this.outerOperator = outerOperator;
        this.innerOperator = innerOperator;
        this.joinExpression = joinExpression;
        // Initialize the join operation by fetching the first tuples from each table
        outerTuple = outerOperator.getNextTuple(); // Fetch the first tuple from the outer table
        innerTuple = innerOperator.getNextTuple(); // Fetch the first tuple from the inner table
    }

    /**
     * Retrieves the next tuple resulting from the join operation.
     * This method implements a simple nested loop join algorithm.
     * @return Next tuple resulting from the join operation, or null if there are no more tuples to join
     */
    @Override
    public Tuple getNextTuple() {
        try {
            Tuple resultTuple = null; // Variable to hold the resulting tuple after join operation
            while (outerTuple != null) { // Loop through all tuples from the outer table
                JoinEvalExpression joinEvalExpression = new JoinEvalExpression(outerTuple, innerTuple, joinExpression);
                // If there is no join condition or the tuples satisfy the join condition
                if (joinExpression == null || Boolean.parseBoolean(joinEvalExpression.evaluate().toString())) {
                    // Create a new tuple by combining attributes from both tuples
                    resultTuple = new Tuple(outerTuple, innerTuple);
                }
                // Update the inner tuple
                if (innerTuple != null) { // If there are more tuples in the inner table
                    innerTuple = innerOperator.getNextTuple(); // Get the next tuple from the inner table
                }
                // If all tuples from the inner table have been processed
                if (innerTuple == null) {
                    innerOperator.reset(); // Reset the inner operator to start scanning the inner table again
                    innerTuple = innerOperator.getNextTuple(); // Get the first tuple from the inner table
                    outerTuple = outerOperator.getNextTuple(); // Get the next tuple from the outer table
                }
                // If a tuple satisfying the join condition is found, return it
                if (resultTuple != null) {
                    return resultTuple;
                }
            }
        } catch (JSQLParserException exceptions) {
            // Handle any parsing exceptions
            exceptions.printStackTrace();
        }
        // If no more tuples satisfy the join condition, return null
        return null;
    }

    // Not used
    @Override
    public void reset() {
        // Method not implemented as it is not used
    }
}
