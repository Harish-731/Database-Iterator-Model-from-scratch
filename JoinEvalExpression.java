package ed.inf.adbs.lightdb;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.*;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;

import java.util.Stack;

/**
 * Evaluates whether two tuples satisfy a join expression.
 */
public class JoinEvalExpression {
    // Tuples to evaluate the expression
    private Tuple leftTuple;
    private Tuple rightTuple;
    // Expression to evaluate
    private Expression expression;

    /**
     * Constructs a JoinEvalExpression with the given tuples and expression.
     * @param leftTuple left tuple
     * @param rightTuple right tuple
     * @param expression join expression to evaluate
     */
    public JoinEvalExpression(Tuple leftTuple, Tuple rightTuple, Expression expression) {
        this.leftTuple = leftTuple;
        this.rightTuple = rightTuple;
        this.expression = expression;
    }

    /**
     * Evaluates the join expression for the given tuples.
     * @return Object (boolean) true if the tuples satisfy the join expression, false otherwise
     * @throws JSQLParserException if there is an error parsing the expression
     */
    public Object evaluate() throws JSQLParserException {
        // Stack to store values and intermediate results during expression evaluation
        final Stack<Object> stack = new Stack<>();
        // Parse the expression string into a JSQLParser expression object
        Expression parsedExpression = CCJSqlParserUtil.parseCondExpression(expression.toString());
        // ExpressionDeParser is used to traverse and evaluate the parsed expression
        ExpressionDeParser deparser = new ExpressionDeParser() {
            @Override
            public void visit(LongValue longValue) {
                super.visit(longValue);
                // Pushes the long value onto the stack
                stack.push(longValue.getValue());
            }

            @Override
            public void visit(Column column) {
                super.visit(column);
                // Get the position of the column in the schema using the DatabaseCatalog
                int columnIndex = DatabaseCatalog.getAttributePosition(column.toString());
                // Pushes the value of the column from either leftTuple or rightTuple onto the stack
                if (leftTuple.getSchema().contains(column.toString()))
                    stack.push(leftTuple.getValuePos(columnIndex));
                else
                    stack.push(rightTuple.getValuePos(columnIndex));
            }

            @Override
            public void visit(AndExpression andExpression) {
                super.visit(andExpression);
                // Evaluates the right and left operands of the AND expression
                boolean rightOperand = Boolean.parseBoolean((stack.pop()).toString());
                boolean leftOperand = Boolean.parseBoolean((stack.pop()).toString());
                // Pushes the result of the AND operation onto the stack
                stack.push(leftOperand && rightOperand);
            }

            // Comparison operators evaluation
            // Pushes the result of the respective comparison onto the stack

            @Override
            public void visit(EqualsTo equalsTo) {
                super.visit(equalsTo);
                long rightValue = new Long(stack.pop().toString());
                long leftValue = new Long(stack.pop().toString());
                stack.push(leftValue == rightValue);
            }

            @Override
            public void visit(GreaterThan greaterThan) {
                super.visit(greaterThan);
                long rightValue = new Long(stack.pop().toString());
                long leftValue = new Long(stack.pop().toString());
                stack.push(leftValue > rightValue);
            }

            @Override
            public void visit(GreaterThanEquals greaterThanEquals) {
                super.visit(greaterThanEquals);
                long rightValue = new Long(stack.pop().toString());
                long leftValue = new Long(stack.pop().toString());
                stack.push(leftValue >= rightValue);
            }

            @Override
            public void visit(MinorThan minorThan) {
                super.visit(minorThan);
                long rightValue = new Long(stack.pop().toString());
                long leftValue = new Long(stack.pop().toString());
                stack.push(leftValue < rightValue);
            }

            @Override
            public void visit(MinorThanEquals minorThanEquals) {
                super.visit(minorThanEquals);
                long rightValue = new Long(stack.pop().toString());
                long leftValue = new Long(stack.pop().toString());
                stack.push(leftValue <= rightValue);
            }

            @Override
            public void visit(NotEqualsTo notEqualsTo) {
                super.visit(notEqualsTo);
                long rightValue = new Long(stack.pop().toString());
                long leftValue = new Long(stack.pop().toString());
                stack.push(leftValue != rightValue);
            }
        };

        // StringBuilder to build the expression string during traversal
        StringBuilder buffer = new StringBuilder();
        deparser.setBuffer(buffer);
        // Traverse and evaluate the parsed expression using the ExpressionDeParser
        parsedExpression.accept(deparser);

        // Return the final result from the stack (as boolean)
        return Boolean.parseBoolean(stack.pop().toString());
    }
}
