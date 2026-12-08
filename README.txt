LOGIC FOR EXTRACTING 'JOIN CONDITIONS' FROM THE 'WHERE' CLAUSE 

1. **Splitting the WHERE Clause**:
   The WHERE clause is initially split into individual expressions. This is achieved in the `splitExpressions()` method. Each expression represents a condition, and the expressions are separated by splitting the conjunction of expressions constituting the WHERE clause into a list of expressions. Each expression takes the form A op B, where op can be =, !=, <, >, <=, or >=.

2. **Identifying Tables Involved**:
   For each expression in the WHERE clause, we identify the tables involved. This is done in the `getTablesFromExpression()` method. The method examines the structure of the expression and extracts table names. If the expression contains column references (which are expected to be in the format "tableName.columnName"), those table names are added to the list of involved tables.

3. **Categorizing Conditions**:
   The conditions are categorized as either selection conditions or join conditions based on the number of tables involved. If an expression involves only one table, it is considered a selection condition. If it involves multiple tables, it is considered a join condition.

4. **Joining Conditions for Each Table**:
   After categorizing the conditions, we organize them by table. For each table, we collect all the selection conditions and join conditions involving that table. This is done using HashMaps (`auxSelectionConds` and `auxJoinConds`) to store the conditions for each table.

5. **Joining Expressions**:
   Once we have collected all conditions for each table, we join them using AND operators. This is done in the `joinExpressions()` method. It takes a list of expressions and encapsulates all the expressions within the List<Expression> associated with the same table.

6. **Storing Join Conditions**:
   Finally, the join conditions for each table are stored in the `joinConditions` HashMap. Each entry in the HashMap corresponds to a table, and its value is the expression representing the join conditions involving that table.


⁜ The implementation of the join operator can be found in the constructor method of the SelectStatement class, starting at line 85.


⟫ Regarding the getNextTuple method, classes such as SortOperator and DuplicateEliminationOperator do not require it to be invoked because they need to process all output from their child operators to sort and eliminate duplicates, respectively. Therefore, these classes do not implement the getNextTuple method.

⟫ Similarly, the reset method is utilized to reset the buffer reader for subsequent tuple retrieval. It is only called by the join operator during the join operation (such as SNLJ). Therefore, subsequent operators in the query plan, like SortOperator and DuplicateEliminationOperator, do not invoke the reset method. Consequently, the reset method in these classes remains empty without any implementation.

OPTIMIZATION:

1. **Scan Operator Generation**:
   - The plan starts with a Scan Operator for the first table in the schema.
   - If there's a selection condition on this table, a Select Operator is applied to filter rows based on the condition.

2. **Join Operators**:
   - For subsequent tables in the schema, Scan Operators are generated.
   - If there's a selection condition on these tables, Select Operators are applied similarly.
   - Join Operators are then created to combine tables based on join conditions.

3. **Projection**:
   - If selectedAttributes specify specific columns to be projected, a Project Operator is applied to restrict the output to those columns.

4. **Aggregation (SUM)**:
   - The SUM functionality is under implementation. Hence, it's not included in the current plan. This part needs to be completed for SUM aggregation optimization.

5. **Group By**:
   - If there's a GROUP BY clause in the query and no aggregation functions like SUM are present, the plan sorts the tuples using a Sort Operator.
   - It then applies a Duplicate Elimination Operator to remove duplicate tuples based on the sorted order.
   - Finally, the resulting unique tuples are dumped.

6. **Order By**:
   - If there's an ORDER BY clause in the query:
     - The tuples are sorted using a Sort Operator.
     - If there's also a DISTINCT clause:
       - Duplicate Elimination is performed on the sorted tuples.
       - The resulting unique tuples are dumped.
     - If there's no DISTINCT clause:
       - The sorted tuples are dumped directly.

7. **Distinct Clause**:
   - If there's only a DISTINCT clause without an ORDER BY clause:
     - The tuples are sorted anyway.
     - Duplicate Elimination is performed on the sorted tuples.
     - The resulting unique tuples are dumped.

8. **Basic Dump**:
   - If there are no ORDER BY or DISTINCT clauses:
     - The tuples are dumped using a basic dump method.

Optimizations outcomes:
- The plan optimally leverages existing operators where possible, such as using Sort and Duplicate Elimination operators for GROUP BY and DISTINCT processing.
- It applies filters early in the plan, reducing the number of tuples to be processed in subsequent operations.
- It handles special cases like GROUP BY and DISTINCT efficiently, avoiding unnecessary sorting or duplicate elimination where not needed.


↪ NOTE:

I was not able to make a completely working SumOperator class for all query types using SUM in the given time, so I skipped the operator with the SUM function. However, I still managed to efficiently use existing operators to handle query statements containing GROUP BY clauses without SUM functions.
