package ed.inf.adbs.lightdb;

import java.io.*;
import java.util.*;

/**
 * Singleton class used to manage database information such as paths, schema, and data.
 */
public class DatabaseCatalog {
    // Singleton instance
    private static DatabaseCatalog instance = null;
    // Paths
    private static String outputFilePath = "";
    private static String dataFolderPath = "";
    private static String schemaFilePath = "";
    // Aliases mapping table alias to table name
    private static HashMap<String, String> tableAliases = new HashMap<>();
    // Attribute positions in schema
    private static HashMap<String, Integer> attributePositions = new HashMap<>();

    /**
     * Private constructor to prevent instantiation from outside.
     */
    private DatabaseCatalog() {}

    /**
     * Returns the instance of DatabaseCatalog.
     * @return DatabaseCatalog instance
     */
    public static DatabaseCatalog getInstance() {
        if (instance == null)
            instance = new DatabaseCatalog();
        return instance;
    }

    /**
     * Initializes the DatabaseCatalog with provided database and output file paths.
     * @param dbPath database directory path
     * @param outputPath output file path
     */
    public void initialize(String dbPath, String outputPath) {
        try {
            dataFolderPath = dbPath + "/data";
            schemaFilePath = dbPath + "/schema.txt";
            outputFilePath = outputPath;

            // Clearing previous data
            tableAliases.clear();
            attributePositions.clear();

            // Reading schema file to populate attribute positions
            BufferedReader schemaReader = new BufferedReader(new FileReader(schemaFilePath));
            String line;
            while ((line = schemaReader.readLine()) != null) {
                String[] splitLine = line.split("\\s+");
                for (int i = 1; i < splitLine.length; ++i)
                    attributePositions.put(splitLine[0] + "." + splitLine[i], i - 1);
            }
            schemaReader.close();

            // Clearing output file
            BufferedWriter outputWriter = new BufferedWriter(new FileWriter(outputFilePath));
            outputWriter.write("");
            outputWriter.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Returns the path of a table's data file.
     * @param tableName table name or alias
     * @return path of the table's data file
     */
    public static String getTablePath(String tableName) {
        String actualTableName = (tableAliases.isEmpty()) ? tableName : tableAliases.get(tableName);
        return dataFolderPath + "/" + actualTableName + ".csv";
    }

    /**
     * Sets the table aliases.
     * @param aliases table alias-table name mapping
     */
    public static void setTableAliases(HashMap<String, String> aliases) {
        DatabaseCatalog.tableAliases = aliases;
    }

    /**
     * Returns the output file path.
     * @return output file path
     */
    public static String getOutputFilePath() {
        return outputFilePath;
    }

    /**
     * Returns the position of the attribute in the table's schema.
     * @param attribute attribute of a table (structure: Table.Attr or Alias.Attr)
     * @return position of the attribute in the table's schema
     */
    public static int getAttributePosition(String attribute) {
        if (attribute.equals("*")) return -1; // '*' indicates all attributes

        if (tableAliases.isEmpty())
            return attributePositions.get(attribute);
        else {
            String[] splitAttribute = attribute.split("\\.");
            return attributePositions.get(tableAliases.get(splitAttribute[0]) + "." + splitAttribute[1]);
        }
    }

    /**
     * Returns the schema (attributes) of a table.
     * @param tableName table name or alias
     * @return list of attributes for the given table
     */
    public static List<String> getTableSchema(String tableName) {
        List<String> schema = new ArrayList<>();
        try {
            BufferedReader schemaReader = new BufferedReader(new FileReader(schemaFilePath));
            String line;
            String actualTableName = (tableAliases.isEmpty()) ? tableName : tableAliases.get(tableName);
            while ((line = schemaReader.readLine()) != null) {
                String[] splitLine = line.split("\\s+");
                if (splitLine[0].equals(actualTableName)) {
                    for (int i = 1; i < splitLine.length; ++i)
                        schema.add(tableName + "." + splitLine[i]);
                }
            }
            schemaReader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return schema;
    }
}
