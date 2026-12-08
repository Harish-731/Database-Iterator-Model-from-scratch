package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;

/**
 * Class that represents the select operator.
 */
public class SelectOperator extends Operator {
    // Child operator (scan)
    private ScanOperator scanOperator;
    // Expression to evaluate for selection
    private Expression selectionExpression;

    /**
     * Constructs a SelectOperator with the specified scan operator and selection expression.
     * @param scanOperator The scan operator (child)
     * @param selectionExpression The expression to evaluate for selection
     */
    public SelectOperator(ScanOperator scanOperator, Expression selectionExpression) {
        this.scanOperator = scanOperator;
        this.selectionExpression = selectionExpression;
    }

    /**
     * Retrieves the next tuple that satisfies the selection expression.
     * @return The next tuple that satisfies the selection expression, or null if no more tuples satisfy the expression
     */
    @Override
    public Tuple getNextTuple() {
        try {
            Tuple currentTuple = scanOperator.getNextTuple(); // Get the next tuple from the scan operator
            while (currentTuple != null) {
                // Evaluate the selection condition for the current tuple
                Expression selectionCondition = SelectStatement.getConditionTable(scanOperator.getTableName());
                SelectEvalExpression selectEvalExpression = new SelectEvalExpression(currentTuple, selectionCondition);
                if (Boolean.parseBoolean(selectEvalExpression.evaluate().toString())) {
                    // If the tuple satisfies the selection condition, return it
                    return currentTuple;
                }
                // Move to the next tuple
                currentTuple = scanOperator.getNextTuple();
            }
        } catch (JSQLParserException e) {
            e.printStackTrace();
        }
        return null; // No more tuples satisfy the selection condition
    }

    /**
     * Resets the state of the select operator by calling the reset method of the child operator.
     */
    @Override
    public void reset() {
        scanOperator.reset(); // Reset the child operator (scan operator)
    }
}
