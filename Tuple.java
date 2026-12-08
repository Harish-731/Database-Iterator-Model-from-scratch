package ed.inf.adbs.lightdb;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Class that represents a tuple of a table's data.
 */
public class Tuple {
    // Array to store tuple values
    private long[] values;
    // List to store tuple schema
    private List<String> schema;

    /**
     * Constructs a Tuple object with the specified values and schema.
     * @param values The tuple values
     * @param schema The schema of the tuple
     */
    public Tuple(long[] values, List<String> schema) {
        this.values = values;
        this.schema = schema;
    }

    /**
     * Constructs a Tuple object by joining two tuples.
     * @param leftTuple The left tuple
     * @param rightTuple The right tuple
     */
    public Tuple(Tuple leftTuple, Tuple rightTuple) {
        values = new long[leftTuple.getTupleSize() + rightTuple.getTupleSize()];
        // Fill the new tuple with values from the left tuple
        for (int i = 0; i < values.length; ++i) {
            if (i < leftTuple.getTupleSize())
                values[i] = leftTuple.getValuePos(i);
            else
                values[i] = rightTuple.getValuePos(i - leftTuple.getTupleSize());
        }
        schema = new ArrayList<>();
        schema.addAll(leftTuple.getSchema());
        schema.addAll(rightTuple.getSchema());
    }

    /**
     * Returns the value of the tuple at the specified position.
     * @param position The position of the value in the tuple
     * @return The value of the tuple at the specified position
     */
    public long getValuePos(int position) {
        return values[position];
    }

    /**
     * Returns the tuple values.
     * @return The tuple values
     */
    public long[] getValues() {
        return values;
    }

    /**
     * Returns the size of the tuple.
     * @return The size of the tuple
     */
    public int getTupleSize() {
        return values.length;
    }

    /**
     * Returns a string representation of the tuple values.
     * @return A string representation of the tuple values
     */
    @Override
    public String toString() {
        StringBuilder tupleString = new StringBuilder();
        for (int i = 0; i < values.length; ++i) {
            tupleString.append(values[i]);
            if (i != values.length - 1) tupleString.append(", ");
        }
        return tupleString.toString();
    }

    /**
     * Appends the tuple to the end of the output file.
     */
    public void dump() {
        try {
            String outputPath = DatabaseCatalog.getOutputFilePath();
            String tupleString = this.toString() + "\n";
            BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath, true));
            writer.write(tupleString);
            writer.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Returns the tuple's schema.
     * @return The tuple's schema
     */
    public List<String> getSchema() {
        return schema;
    }

    /**
     * Returns the position of an attribute in the tuple's schema.
     * @param attribute The attribute to find the position of
     * @return The position of the attribute in the tuple's schema
     */
    public int getAttributePosition(String attribute) {
        if (attribute.equals("*")) return -1;
        return schema.indexOf(attribute);
    }

}
