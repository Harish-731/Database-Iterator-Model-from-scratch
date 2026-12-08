package ed.inf.adbs.lightdb;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;

/**
 * Represents the scan operator, which reads tuples from a data file.
 */
public class ScanOperator extends Operator {
    // Name of the table to be scanned
    private String tableName;
    // Path of the table's data file
    private String dataFilePath;
    // BufferedReader to read the data file
    private BufferedReader bufferedReader;

    /**
     * Constructs a ScanOperator for the specified table.
     * @param tableName Name of the table to be scanned
     */
    public ScanOperator(String tableName) {
        try {
            this.tableName = tableName;
            this.dataFilePath = DatabaseCatalog.getTablePath(tableName);
            bufferedReader = new BufferedReader(new FileReader(dataFilePath));
        } catch (FileNotFoundException e) {
            // Handle file not found exception
            e.printStackTrace();
        }
    }

    /**
     * Reads the next line of the data file and constructs a tuple from it.
     * @return Tuple representing the next line of data, or null if there are no more lines
     */
    @Override
    public Tuple getNextTuple() {
        try {
            String line = bufferedReader.readLine(); // Read the next line from the data file
            if (line == null) return null; // If there are no more lines, return null
            String[] parts = line.split(","); // Split the line into individual values (assuming CSV format)
            long[] columnValues = new long[parts.length]; // Array to store the values of the new tuple
            for (int i = 0; i < parts.length; ++i)
                columnValues[i] = Long.parseLong(parts[i].trim()); // Parse each value and add it to the array
            // Create a new tuple with the parsed values and the schema of the table
            return new Tuple(columnValues, DatabaseCatalog.getTableSchema(tableName));
        } catch (IOException e) {
            // Handle IO exception
            return null;
        }
    }

    /**
     * Resets the BufferedReader to the beginning of the data file.
     * Used when resetting the operator (e.g., in a join operation).
     */
    @Override
    public void reset() {
        try {
            bufferedReader.close(); // Close the existing BufferedReader
            bufferedReader = new BufferedReader(new FileReader(dataFilePath)); // Create a new BufferedReader
        } catch (IOException e) {
            // Handle IO exception
            e.printStackTrace();
        }
    }

    /**
     * Returns the name of the table associated with the scan operator.
     * @return Table name
     */
    public String getTableName() {
        return tableName;
    }
}
