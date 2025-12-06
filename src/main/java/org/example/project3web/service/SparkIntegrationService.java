package org.example.project3web.service;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.functions;
import org.example.project3web.dto.Expense;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.sum;
//metodlarda veriler hep spark.read ile cassandra databaseinnden okunuyor
@Service //bean oluşturuldu, öteki classalarda servis layerım @Autowired ile kullanılıyor
public class SparkIntegrationService {

    private SparkSession spark;   // sparksession object to do all transactions with spark

    private static final String KEYSPACE = "pos";

    @PostConstruct //bir kerelik proje ayağa kaldırılıyor.
    public void init() {
        this.spark = SparkSession.builder()
                .appName("Project3Web")
                .master("local[*]")
                .config("spark.cassandra.connection.host", "127.0.0.1")
                .getOrCreate();
    }

    public List<Expense> getExpensesByEmp(int empno, String tableName) {
        try {
            Dataset<Row> df = spark.read()
                    .format("org.apache.spark.sql.cassandra")
                    .option("keyspace", KEYSPACE)
                    .option("table", tableName)
                    .load();

            df = df.filter(col("user_id").equalTo(empno))
                    .withColumn("total",
                            col("price").cast("double")
                                    .multiply(col("item_count").cast("int"))
                    );

            List<Row> rows = df.collectAsList();
            List<Expense> expenses = new ArrayList<>();

            for (Row r : rows) {
                expenses.add(new Expense(
                        r.getAs("transaction_time").toString(),
                        r.getAs("item_description"),
                        r.getAs("item_type"),
                        r.getAs("item_count"),
                        r.getAs("price"),
                        r.getAs("total")
                ));
            }

            return expenses;

        } catch (Exception e) {
            System.err.println("Employee based expense error" + e.getMessage());
            return Collections.emptyList();
        }
    }


    public double getTotalExpenseByEmp(int empno, String tableName) {
        try {
            Dataset<Row> df = spark.read()
                    .format("org.apache.spark.sql.cassandra")
                    .option("keyspace", KEYSPACE)
                    .option("table", tableName)
                    .load();

            df = df.filter(col("user_id").equalTo(empno))
                    .withColumn(
                            "total",
                            col("price").cast("double")
                                    .multiply(col("item_count").cast("int"))
                    );

            Row result = df.agg(sum("total")).first();
            return result != null ? result.getDouble(0) : 0.0;

        } catch (Exception e) {
            System.err.println("Error:Person specific summation failed" + e.getMessage());
            return 0.0;
        }
    }

    public double getTotalExpenseAuto(int empno) {
        String[] tables = {"accounting", "research", "sales", "operations"};
        double total = 0;

        for (String t : tables) {
            try {
                Dataset<Row> df = spark.read()
                        .format("org.apache.spark.sql.cassandra")
                        .option("keyspace", KEYSPACE)
                        .option("table", t)
                        .load();

                df = df.filter(col("user_id").equalTo(empno))
                        .withColumn("total", col("price").multiply(col("item_count")));

                Row result = df.agg(sum("total")).first();

                if (result != null && !result.isNullAt(0)) {
                    total += result.getDouble(0);
                }

            } catch (Exception ignored) {}
        }

        return total;
    }


    public String getDeptTableName(int deptno) {
        if (deptno == 10) return "accounting";
        if (deptno == 20) return "research";
        if (deptno == 30) return "sales";
        if (deptno == 40) return "operations";
        return "accounting";
    }

   //!extra departmanların toplam harcaması
    public double getDeptTotal(int deptno) {
        try {
            String table = getDeptTableName(deptno);

            Dataset<Row> df = spark.read()
                    .format("org.apache.spark.sql.cassandra")
                    .option("keyspace", KEYSPACE)
                    .option("table", table)
                    .load();
            //price ile item count'ı çarparak toplam harcamayı buluyor yani örenğin smith kişisi 3 tane buzdolabı aldı. 3*buzdolabının fiyatı
            df = df.withColumn(
                    "total",
                    col("price").cast("double")
                            .multiply(col("item_count").cast("int"))
            );

            Row result = df.agg(sum("total")).first();  //total columnların hepsini topluyor: agg, multiply spark metodları
            return result.getDouble(0);

        } catch (Exception e) {
            System.err.println("Error dept total " + e.getMessage());
            return 0.0;
        }
    }

   public double calculateTotalExpense() {
       try {
           String[] tables = {"accounting", "research", "sales", "operations"};

           double total = 0;

           for (String t : tables) {
               Dataset<Row> df = spark.read()
                       .format("org.apache.spark.sql.cassandra")
                       .option("keyspace", KEYSPACE)
                       .option("table", t)
                       .load();

               df = df.withColumn(
                       "total",
                       col("price").cast("double")
                               .multiply(col("item_count").cast("int"))
               );

               Row result = df.agg(sum("total")).first();

               if (result != null && !result.isNullAt(0)) {
                   total += result.getDouble(0);
               }
           }

           return total;

       } catch (Exception e) {
           System.err.println("Overall total error" + e.getMessage());
           return 0;
       }
   }

    public List<Expense> getExpensesByEmpAllTables(int empno) {
        String[] tables = {"accounting", "research", "sales", "operations"};
        List<Expense> resultList = new ArrayList<>();

        for (String t : tables) {
            try {
                Dataset<Row> df = spark.read()
                        .format("org.apache.spark.sql.cassandra")
                        .option("keyspace", KEYSPACE)
                        .option("table", t)
                        .load();

                df = df.filter(col("user_id").equalTo(empno))
                        .withColumn("total",
                                col("price").cast("double")
                                        .multiply(col("item_count").cast("int"))
                        );

                List<Row> rows = df.collectAsList();

                for (Row r : rows) {
                    resultList.add(new Expense(
                            r.getAs("transaction_time").toString(),
                            r.getAs("item_description"),
                            r.getAs("item_type"),
                            r.getAs("item_count"),
                            r.getAs("price"),
                            r.getAs("total")
                    ));
                }

            } catch (Exception ignored) {}
        }

        return resultList;
    }

    public double getTotalExpenseByEmpAllTables(int empno) {
        String[] tables = {"accounting", "research", "sales", "operations"};
        double total = 0;

        for (String t : tables) {
            try {
                Dataset<Row> df = spark.read()
                        .format("org.apache.spark.sql.cassandra")
                        .option("keyspace", KEYSPACE)
                        .option("table", t)
                        .load();

                df = df.filter(col("user_id").equalTo(empno))
                        .withColumn("total", col("price").multiply(col("item_count")));

                Row result = df.agg(sum("total")).first();

                if (result != null && !result.isNullAt(0)) {
                    total += result.getDouble(0);
                }

            } catch (Exception ignored) {}
        }

        return total;
    }


    @PreDestroy
    public void destroy() {
        spark.stop();
    }
}
