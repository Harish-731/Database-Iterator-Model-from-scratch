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
 * Class used to evaluate if a tuple fulfills the conditions of a select expression.
 */
public class SelectEvalExpression {
    // Tuple to evaluate the expression on
    private Tuple tuple;
    // Expression to evaluate
    private Expression expression;

    /**
     * Constructs a SelectEvalExpression for the specified tuple and expression.
     * @param tuple Tuple to evaluate the expression on
     * @param expression Expression to evaluate
     */
    public SelectEvalExpression(Tuple tuple, Expression expression) {
        this.tuple = tuple;
        this.expression = expression;
    }

    /**
     * Evaluates the select expression on the tuple.
     * @return Object (boolean)True if the tuple fulfills the expression, false otherwise
     * @throws JSQLParserException If an error occurs during expression parsing
     */
    public Object evaluate() throws JSQLParserException {
        // Stack to store intermediate results during expression evaluation
        final Stack<Object> stack = new Stack<>();
        // Parse the expression
        Expression parseExpression = CCJSqlParserUtil.parseCondExpression(expression.toString());
        // ExpressionDeParser to traverse and evaluate the expression
        ExpressionDeParser deparser = new ExpressionDeParser() {
            @Override
            public void visit(LongValue longValue) {
                // Pushes the long value to the stack
                super.visit(longValue);
                stack.push(longValue.getValue());
            }

            @Override
            public void visit(Column column) {
                // Pushes the value of the column to the stack
                super.visit(column);
                // Get the position of the column in the tuple's schema
                int columnIndex = DatabaseCatalog.getAttributePosition(column.toString());
                // Push the value of the column in the tuple to the stack
                stack.push(tuple.getValuePos(columnIndex));
            }

            @Override
            public void visit(AndExpression andExpression) {
                // Evaluates the result of an AND expression
                super.visit(andExpression);
                // Pop the right and left operands from the stack
                boolean rightOperand = Boolean.parseBoolean(stack.pop().toString());
                boolean leftOperand = Boolean.parseBoolean(stack.pop().toString());
                // Push the result of the AND operation to the stack
                stack.push(leftOperand && rightOperand);
            }

            @Override
            public void visit(EqualsTo equalsTo) {
                // Evaluates the result of an EQUALS TO expression
                super.visit(equalsTo);
                long rightOperand = Long.parseLong(stack.pop().toString());
                long leftOperand = Long.parseLong(stack.pop().toString());
                stack.push(leftOperand == rightOperand);
            }

            @Override
            public void visit(GreaterThan greaterThan) {
                // Evaluates the result of a GREATER THAN expression
                super.visit(greaterThan);
                long rightOperand = Long.parseLong(stack.pop().toString());
                long leftOperand = Long.parseLong(stack.pop().toString());
                stack.push(leftOperand > rightOperand);
            }

            @Override
            public void visit(GreaterThanEquals greaterThanEquals) {
                // Evaluates the result of a GREATER THAN OR EQUALS expression
                super.visit(greaterThanEquals);
                long rightOperand = Long.parseLong(stack.pop().toString());
                long leftOperand = Long.parseLong(stack.pop().toString());
                stack.push(leftOperand >= rightOperand);
            }

            @Override
            public void visit(MinorThan minorThan) {
                // Evaluates the result of a MINOR THAN expression
                super.visit(minorThan);
                long rightOperand = Long.parseLong(stack.pop().toString());
                long leftOperand = Long.parseLong(stack.pop().toString());
                stack.push(leftOperand < rightOperand);
            }

            @Override
            public void visit(MinorThanEquals minorThanEquals) {
                // Evaluates the result of a MINOR THAN OR EQUALS expression
                super.visit(minorThanEquals);
                long rightOperand = Long.parseLong(stack.pop().toString());
                long leftOperand = Long.parseLong(stack.pop().toString());
                stack.push(leftOperand <= rightOperand);
            }

            @Override
            public void visit(NotEqualsTo notEqualsTo) {
                // Evaluates the result of a NOT EQUALS TO expression
                super.visit(notEqualsTo);
                long rightOperand = Long.parseLong(stack.pop().toString());
                long leftOperand = Long.parseLong(stack.pop().toString());
                stack.push(leftOperand != rightOperand);
            }
        };

        StringBuilder buffer = new StringBuilder();
        deparser.setBuffer(buffer);
        parseExpression.accept(deparser); // Evaluate the expression using the ExpressionDeParser

        // The top of the stack contains the final result of the expression evaluation
        return Boolean.parseBoolean(stack.pop().toString());
    }
}
