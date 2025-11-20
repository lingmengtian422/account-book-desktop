package com.example;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

public class DBUtil {
    private Connection connection;
    private static final String DB_URL = "jdbc:sqlite:account_book.db";

    public DBUtil() {
        initializeDatabase();
        initializeDefaultCategories();
    }

    // 初始化数据库连接和表结构
    private void initializeDatabase() {
        try {
            // 加载SQLite JDBC驱动
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(DB_URL);
            createTables();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 创建数据库表
    private void createTables() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            // 创建分类表
            stmt.execute("CREATE TABLE IF NOT EXISTS categories (" +
                    "category_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL UNIQUE," +
                    "is_default INTEGER NOT NULL DEFAULT 0)");

            // 创建交易表
            stmt.execute("CREATE TABLE IF NOT EXISTS transactions (" +
                    "transaction_id TEXT PRIMARY KEY," +
                    "trade_time INTEGER NOT NULL," +
                    "amount REAL NOT NULL," +
                    "payment_source TEXT," +
                    "remark TEXT," +
                    "category_id INTEGER NOT NULL," +
                    "is_deleted INTEGER DEFAULT 0," +
                    "FOREIGN KEY (category_id) REFERENCES categories(category_id))");

            // 创建标签表
            stmt.execute("CREATE TABLE IF NOT EXISTS tags (" +
                    "tag_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL UNIQUE)");

            // 创建交易-标签关联表
            stmt.execute("CREATE TABLE IF NOT EXISTS transaction_tag (" +
                    "transaction_id TEXT NOT NULL," +
                    "tag_id INTEGER NOT NULL," +
                    "PRIMARY KEY (transaction_id, tag_id)," +
                    "FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id)," +
                    "FOREIGN KEY (tag_id) REFERENCES tags(tag_id))");
        }
    }

    // 初始化默认分类
    private void initializeDefaultCategories() {
        String[] defaultCats = {"餐饮美食", "交通出行", "购物消费", "薪资收入", "理财收益", "水电燃气"};
        
        try (PreparedStatement pstmt = connection.prepareStatement(
                "INSERT OR IGNORE INTO categories (name, is_default) VALUES (?, ?)")) {
            
            for (String cat : defaultCats) {
                pstmt.setString(1, cat);
                pstmt.setInt(2, 1);
                pstmt.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 获取所有交易
    public List<Transaction> getAllTransactions(boolean includeDeleted) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT t.*, c.category_id as cat_id, c.name as cat_name, c.is_default as cat_default " +
                     "FROM transactions t " +
                     "JOIN categories c ON t.category_id = c.category_id " +
                     (includeDeleted ? "" : "WHERE t.is_deleted = 0 ") +
                     "ORDER BY t.trade_time DESC";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                Transaction transaction = resultSetToTransaction(rs);
                transactions.add(transaction);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return transactions;
    }



    // 按时间范围查询交易
    public List<Transaction> getTransactionsByTime(long startTime, long endTime) {
        List<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT t.*, c.category_id as cat_id, c.name as cat_name, c.is_default as cat_default " +
                     "FROM transactions t " +
                     "JOIN categories c ON t.category_id = c.category_id " +
                     "WHERE t.is_deleted = 0 AND t.trade_time BETWEEN ? AND ? " +
                     "ORDER BY t.trade_time DESC";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setLong(1, startTime);
            pstmt.setLong(2, endTime);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Transaction transaction = resultSetToTransaction(rs);
                    transactions.add(transaction);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return transactions;
    }

    // 获取所有分类
    public List<Category> getAllCategories() {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT category_id, name, is_default FROM categories ORDER BY category_id";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                int id = rs.getInt("category_id");
                String name = rs.getString("name");
                boolean isDefault = rs.getInt("is_default") == 1;
                categories.add(new Category(id, name, isDefault));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return categories;
    }

    // 获取分类支出
    public double getCategoryExpense(int categoryId, long startTime, long endTime) {
        String sql = "SELECT SUM(ABS(amount)) as total " +
                     "FROM transactions " +
                     "WHERE is_deleted = 0 AND category_id = ? " +
                     "AND amount < 0 AND trade_time BETWEEN ? AND ?";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, categoryId);
            pstmt.setLong(2, startTime);
            pstmt.setLong(3, endTime);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    // 按月份查询收入
    public double getIncomeByMonth(long time) {
        // 计算月份的开始和结束时间
        org.joda.time.DateTime date = new org.joda.time.DateTime(time);
        long monthStart = date.withDayOfMonth(1).withTimeAtStartOfDay().getMillis();
        long monthEnd = date.dayOfMonth().withMaximumValue().withTime(23, 59, 59, 999).getMillis();
        
        String sql = "SELECT SUM(amount) as total " +
                     "FROM transactions " +
                     "WHERE is_deleted = 0 AND amount > 0 " +
                     "AND trade_time BETWEEN ? AND ?";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setLong(1, monthStart);
            pstmt.setLong(2, monthEnd);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    // 软删除交易
    public void deleteTransaction(String transactionId) {
        String sql = "UPDATE transactions SET is_deleted = 1 WHERE transaction_id = ?";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, transactionId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 插入交易
    public void insertTransaction(Transaction transaction) {
        String sql = "INSERT INTO transactions (transaction_id, trade_time, amount, " +
                     "payment_source, remark, category_id, is_deleted) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, transaction.getTransactionId());
            pstmt.setLong(2, transaction.getTradeTime());
            pstmt.setDouble(3, transaction.getAmount());
            pstmt.setString(4, transaction.getPaymentSource());
            pstmt.setString(5, transaction.getRemark());
            pstmt.setInt(6, transaction.getCategory().getCategoryId());
            pstmt.setInt(7, transaction.isDeleted ? 1 : 0);
            
            pstmt.executeUpdate();
            
            // 处理标签关联
            if (!transaction.getTags().isEmpty()) {
                insertTransactionTags(transaction);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 插入交易标签关联
    private void insertTransactionTags(Transaction transaction) {
        String sql = "INSERT INTO transaction_tag (transaction_id, tag_id) VALUES (?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            for (Tag tag : transaction.getTags()) {
                pstmt.setString(1, transaction.getTransactionId());
                pstmt.setInt(2, tag.getTagId());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 从ResultSet构建Transaction对象
    private Transaction resultSetToTransaction(ResultSet rs) throws SQLException {
        String transactionId = rs.getString("transaction_id");
        long tradeTime = rs.getLong("trade_time");
        double amount = rs.getDouble("amount");
        String paymentSource = rs.getString("payment_source");
        String remark = rs.getString("remark");
        
        // 构建Category对象
        int catId = rs.getInt("cat_id");
        String catName = rs.getString("cat_name");
        boolean catDefault = rs.getInt("cat_default") == 1;
        Category category = new Category(catId, catName, catDefault);
        
        // 获取标签
        List<Tag> tags = getTagsByTransactionId(transactionId);
        
        boolean isDeleted = rs.getInt("is_deleted") == 1;
        
        Transaction transaction = new Transaction(transactionId, tradeTime, amount, 
                paymentSource, remark, category, tags);
        transaction.setDeleted(isDeleted);
        
        return transaction;
    }

    // 获取交易关联的标签
    public List<Tag> getTagsByTransactionId(String transactionId) {
        List<Tag> tags = new ArrayList<>();
        String sql = "SELECT t.tag_id, t.name FROM tags t " +
                     "JOIN transaction_tag tt ON t.tag_id = tt.tag_id " +
                     "WHERE tt.transaction_id = ?";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, transactionId);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    int tagId = rs.getInt("tag_id");
                    String name = rs.getString("name");
                    tags.add(new Tag(tagId, name));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tags;
    }

    // 添加自定义分类
    public void addCategory(Category category) {
        String sql = "INSERT INTO categories (name, is_default) VALUES (?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, category.getName());
            pstmt.setInt(2, category.isDefault() ? 1 : 0);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 添加标签
    public void addTag(Tag tag) {
        String sql = "INSERT INTO tags (name) VALUES (?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, tag.getName());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 检查数据库状态
    public void checkDatabaseStatus() {
        try (Statement stmt = connection.createStatement()) {
            System.out.println("数据库状态:");
            
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM categories");
            if (rs.next()) {
                System.out.println("分类数量: " + rs.getInt("count"));
            }
            
            rs = stmt.executeQuery("SELECT COUNT(*) as count FROM transactions WHERE is_deleted = 0");
            if (rs.next()) {
                System.out.println("交易数量: " + rs.getInt("count"));
            }
            
            rs = stmt.executeQuery("SELECT COUNT(*) as count FROM tags");
            if (rs.next()) {
                System.out.println("标签数量: " + rs.getInt("count"));
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 关闭数据库连接
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}