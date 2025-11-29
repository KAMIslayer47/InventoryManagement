import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.List;
public class InventoryManagementSystem {

    private final JFrame frame;
    private JPanel mainContent;
    private Color BG;
    private Color PANEL;
    private Color CYAN;
    private Color TEXT;
    private Color MUTED;
    private Color SIDEBAR_BG;
    private Color BTN_BG;
    private Color BTN_HOVER;
    private Color GLASS_BG;
    private Color HEADER_BG;
    private Color LOW_STOCK_BG;
    private Color LOW_STOCK_BORDER;

    private boolean isDarkMode = true;
    private static final int LOW_STOCK_THRESHOLD = 5;
    private static final int RESTOCK_TARGET = 20;

    private JTable table;
    private DefaultTableModel tableModel;
    private final JLabel lblTotal;
    private final JLabel lblLow;
    private final JLabel lblSales;
    private final JLabel lblCats;
    private JTextField searchField;
    private JPanel sidebar;
    private JPanel topBar;
    private final List<LogEntry> activityLog = new ArrayList<>();
    private static String currentUser = "default";
    private static final File USER_DIR = new File("users");
    private static final File DATA_DIR = new File("inventories");
    private void loadUserInventory() {
        File file = new File(DATA_DIR, currentUser + ".dat");

        if (!file.exists()) {
            System.out.println("No saved data for user: " + currentUser);
            return;
        }

        try {
            ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file));

            int rows = ois.readInt();
            int cols = ois.readInt();

            tableModel.setRowCount(0); // clear old data

            for (int i = 0; i < rows; i++) {
                Object[] row = new Object[cols];
                for (int j = 0; j < cols; j++) {
                    row[j] = ois.readObject();
                }
                tableModel.addRow(row);
            }

            ois.close();
            updateStats();
            table.repaint();

            System.out.println("Loaded inventory for user: " + currentUser);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(frame,
                    "Failed to load user inventory.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
    private void saveUserInventory() {
        try {
            File file = new File(DATA_DIR, currentUser + ".dat");
            ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file));

            int rows = tableModel.getRowCount();
            int cols = tableModel.getColumnCount();

            oos.writeInt(rows);
            oos.writeInt(cols);

            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < cols; j++) {
                    oos.writeObject(tableModel.getValueAt(i, j));
                }
            }

            oos.close();
            System.out.println("Saved inventory for user: " + currentUser);

        } catch (Exception e) {
            System.out.println("Failed to save user inventory!");
        }
    }


    private void showActivityLog() {
        ActivityLogPanel dp = new ActivityLogPanel();
        dp.setVisible(true);
    }

    private class ActivityLogPanel extends JDialog {

        public ActivityLogPanel() {
            super(frame, "Activity Log", true);
            setSize(700, 500);
            setLocationRelativeTo(frame);
            setLayout(new BorderLayout());
            getContentPane().setBackground(BG);

            JPanel header = new JPanel(new BorderLayout());
            header.setBackground(PANEL);
            header.setBorder(new MatteBorder(0, 0, 3, 0, CYAN));

            JLabel title = new JLabel("ACTIVITY LOG");
            title.setForeground(CYAN);
            title.setFont(new Font("Segoe UI", Font.BOLD, 22));
            title.setBorder(new EmptyBorder(15, 20, 15, 20));
            header.add(title);

            String[] cols = {"Timestamp", "Action"};
            DefaultTableModel mdl = new DefaultTableModel(cols, 0);

            for (LogEntry e : activityLog)
                mdl.addRow(new Object[]{e.timestamp, e.action});

            JTable t = new JTable(mdl);
            t.setBackground(PANEL);
            t.setForeground(TEXT);
            t.setRowHeight(28);
            t.setSelectionBackground(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 70));
            t.setSelectionForeground(TEXT);
            t.setShowGrid(false);
            t.setGridColor(new Color(0,0,0,0));

            JTableHeader hdr = t.getTableHeader();
            hdr.setBackground(HEADER_BG);
            hdr.setForeground(CYAN);
            hdr.setFont(new Font("Segoe UI", Font.BOLD, 14));
            hdr.setBorder(new MatteBorder(0, 0, 2, 0, CYAN));

            // ScrollPane background fix
            JScrollPane sp = new JScrollPane(t);
            sp.setBorder(new MatteBorder(2, 2, 2, 2, CYAN));
            sp.getViewport().setBackground(BG);     // dark background matches theme
            sp.setBackground(BG);                   // fallback
            t.setBackground(PANEL);                 // table background matches panel
            t.setForeground(TEXT);                  // text matches theme
            t.setSelectionBackground(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 70));
            t.setSelectionForeground(TEXT);

            add(sp, BorderLayout.CENTER);

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            bottom.setBackground(PANEL);
            bottom.setBorder(new MatteBorder(3, 0, 0, 0, CYAN));

            JButton close = new JButton("Close");
            close.setForeground(TEXT);
            close.setBackground(BTN_BG);
            close.setFont(new Font("Segoe UI", Font.BOLD, 14));
            close.setBorder(new EmptyBorder(8, 20, 8, 20));
            close.addActionListener(e -> dispose());
            bottom.add(close);

            add(bottom, BorderLayout.SOUTH);
        }
    }
    private void refreshActivityLogColors() {
        for (Window w : Window.getWindows()) {
            if (w instanceof ActivityLogPanel p) {

                p.getContentPane().setBackground(BG);

                JScrollPane sp = (JScrollPane) p.getContentPane().getComponent(1);
                sp.getViewport().setBackground(BG);
                sp.setBackground(BG);

                JTable t = (JTable) sp.getViewport().getView();
                t.setBackground(PANEL);
                t.setForeground(TEXT);

                JTableHeader hdr = t.getTableHeader();
                hdr.setBackground(HEADER_BG);
                hdr.setForeground(CYAN);

                p.repaint();
            }
        }
    }


    private static class LogEntry {
        String timestamp;
        String action;

        LogEntry(String timestamp, String action) {
            this.timestamp = timestamp;
            this.action = action;
        }
    }
    private void logAction(String action) {
        String timestamp = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        activityLog.add(new LogEntry(timestamp, action));
    }


    public InventoryManagementSystem() {
        initializeColors();

        frame = new JFrame("Inventory Management System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1250, 720);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BG);

        lblTotal = new JLabel();
        lblLow = new JLabel();
        lblSales = new JLabel();
        lblCats = new JLabel();
        searchField = new JTextField();

        mainContent = new JPanel(new BorderLayout());
        mainContent.setOpaque(false);

        buildUI();
    }

    private void initializeColors() {
        BG = new Color(8, 11, 15);
        PANEL = new Color(15, 18, 23);
        CYAN = new Color(0, 229, 255);
        TEXT = new Color(230, 230, 230);
        MUTED = new Color(150, 150, 160);
        SIDEBAR_BG = new Color(5, 7, 10);
        BTN_BG = new Color(12, 14, 18);
        BTN_HOVER = new Color(20, 23, 28);
        GLASS_BG = new Color(18, 22, 26);
        HEADER_BG = new Color(10, 12, 15);
        LOW_STOCK_BG = new Color(255, 50, 50, 40);
        LOW_STOCK_BORDER = new Color(255, 0, 100);
    }

    private void buildUI() {
        topBar = buildTopBar();
        sidebar = buildSidebar();

        frame.add(topBar, BorderLayout.NORTH);
        frame.add(sidebar, BorderLayout.WEST);

        JPanel inventoryPanel = buildInventory();
        mainContent.add(inventoryPanel, BorderLayout.CENTER);
        frame.add(mainContent, BorderLayout.CENTER);

        setupTable();
    }

    public void showUI() {
        loadUserInventory();
        frame.setVisible(true);
    }

    private static boolean showLoginDialog() {
        JDialog loginDialog = new JDialog((Frame) null, "Login / Sign Up", true);
        loginDialog.setSize(420, 350);
        loginDialog.setLocationRelativeTo(null);
        loginDialog.setLayout(new BorderLayout());
        loginDialog.getContentPane().setBackground(new Color(8, 11, 15));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(15, 18, 23));
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("Welcome");
        title.setForeground(new Color(0, 229, 255));
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);



        JTextField userField = new JTextField();
        styleField(userField);



        JPasswordField passField = new JPasswordField();
        styleField(passField);

        JButton loginBtn = new JButton("Login");
        styleMainButton(loginBtn);

        JButton signupBtn = new JButton("Sign Up");
        styleMainButton(signupBtn);

        panel.add(title);
        panel.add(Box.createVerticalStrut(20));
        // USERNAME BLOCK
        JPanel userBlock = new JPanel();
        userBlock.setLayout(new BoxLayout(userBlock, BoxLayout.Y_AXIS));
        userBlock.setOpaque(false);
        userBlock.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel userLabel = new JLabel("Username:");
        userLabel.setForeground(Color.WHITE);
        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        styleField(userField);
        userField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        userField.setAlignmentX(Component.LEFT_ALIGNMENT);

        userBlock.add(userLabel);
        userBlock.add(Box.createVerticalStrut(3));
        userBlock.add(userField);

        panel.add(userBlock);
        panel.add(Box.createVerticalStrut(20));


// PASSWORD BLOCK
        JPanel passBlock = new JPanel();
        passBlock.setLayout(new BoxLayout(passBlock, BoxLayout.Y_AXIS));
        passBlock.setOpaque(false);
        passBlock.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel passLabel = new JLabel("Password:");
        passLabel.setForeground(Color.WHITE);
        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        styleField(passField);
        passField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        passField.setAlignmentX(Component.LEFT_ALIGNMENT);

        passBlock.add(passLabel);
        passBlock.add(Box.createVerticalStrut(3));
        passBlock.add(passField);

        panel.add(passBlock);
        panel.add(Box.createVerticalStrut(30));

        JPanel btnPanel = new JPanel();
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.Y_AXIS));
        btnPanel.setOpaque(false);
        btnPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        signupBtn.setAlignmentX(Component.CENTER_ALIGNMENT);

        btnPanel.add(loginBtn);
        btnPanel.add(Box.createVerticalStrut(10));
        btnPanel.add(signupBtn);

        panel.add(btnPanel);


        loginDialog.add(panel);

        final boolean[] success = {false};

        loginBtn.addActionListener(e -> {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword());

            if (authenticateUser(user, pass)) {
                currentUser = user;
                success[0] = true;
                loginDialog.dispose();
            } else {
                JOptionPane.showMessageDialog(loginDialog, "Invalid username/password!");
            }
        });

        signupBtn.addActionListener(e -> {
            showSignupDialog(loginDialog);
        });



        loginDialog.setVisible(true);
        return success[0];
    }
    private static void showSignupDialog(JDialog parent) {

        JDialog signup = new JDialog(parent, "Create Account", true);
        signup.setSize(420, 340);
        signup.setLocationRelativeTo(parent);
        signup.setLayout(new BorderLayout());
        signup.getContentPane().setBackground(new Color(8, 11, 15));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(15,18,23));
        panel.setBorder(new EmptyBorder(30,40,30,40));

        JLabel title = new JLabel("Create Account");
        title.setForeground(new Color(0,229,255));
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel userLabel = new JLabel("New Username:");
        userLabel.setForeground(Color.WHITE);


        JTextField userField = new JTextField();
        styleField(userField);

        JLabel passLabel = new JLabel("New Password:");
        passLabel.setForeground(Color.WHITE);

        JPasswordField passField = new JPasswordField();
        styleField(passField);

        JButton createBtn = new JButton("Create Account");
        styleMainButton(createBtn);
        createBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        createBtn.setMaximumSize(new Dimension(300,40));

        panel.add(title);
        panel.add(Box.createVerticalStrut(20));
        panel.add(title);
        panel.add(Box.createVerticalStrut(20));

//
// USERNAME BLOCK
//
        JPanel newUserBlock = new JPanel();
        newUserBlock.setLayout(new BoxLayout(newUserBlock, BoxLayout.Y_AXIS));
        newUserBlock.setOpaque(false);
        newUserBlock.setAlignmentX(Component.CENTER_ALIGNMENT);

        userLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        userField.setAlignmentX(Component.LEFT_ALIGNMENT);
        userField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));

        newUserBlock.add(userLabel);
        newUserBlock.add(Box.createVerticalStrut(3));
        newUserBlock.add(userField);

        panel.add(newUserBlock);
        panel.add(Box.createVerticalStrut(20));

//
// PASSWORD BLOCK
//
        JPanel newPassBlock = new JPanel();
        newPassBlock.setLayout(new BoxLayout(newPassBlock, BoxLayout.Y_AXIS));
        newPassBlock.setOpaque(false);
        newPassBlock.setAlignmentX(Component.CENTER_ALIGNMENT);

        passLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        passField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));

        newPassBlock.add(passLabel);
        newPassBlock.add(Box.createVerticalStrut(3));
        newPassBlock.add(passField);

        panel.add(newPassBlock);
        panel.add(Box.createVerticalStrut(25));

//
// BUTTON
//
        createBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(createBtn);


        signup.add(panel);

        createBtn.addActionListener(e -> {
            String user = userField.getText().trim();
            String pass = new String(passField.getPassword());

            if (signupUser(user, pass)) {
                JOptionPane.showMessageDialog(signup, "Account created successfully!");
                signup.dispose();  // CLOSE THE SIGNUP DIALOG
            }
        });

        signup.setVisible(true);
    }

    private static void styleField(JTextField f) {
        f.setMaximumSize(new Dimension(300, 35));
        f.setBackground(new Color(8, 11, 15));
        f.setForeground(Color.WHITE);
        f.setCaretColor(new Color(0, 229, 255));
        f.setBorder(new MatteBorder(1,1,1,1,new Color(0,229,255)));
    }
    private static void styleMainButton(JButton b) {
        b.setMaximumSize(new Dimension(300,40));
        b.setBackground(new Color(0,229,255));
        b.setForeground(new Color(8,11,15));
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setFocusPainted(false);
    }
    private static boolean signupUser(String user, String pass) {
        if (user.isEmpty() || pass.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Enter username & password!");
            return false;
        }

        try {
            File file = new File(USER_DIR, user + ".user");
            if (file.exists()) {
                JOptionPane.showMessageDialog(null, "User already exists!");
                return false;
            }

            PrintWriter pw = new PrintWriter(file);
            pw.println(user);
            pw.println(pass);
            pw.close();
            return true;

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Error creating account!"+e.getMessage());
            return false;
        }
    }
    private static boolean authenticateUser(String user, String pass) {
        try {
            File file = new File(USER_DIR, user + ".user");
            if (!file.exists()) return false;

            BufferedReader br = new BufferedReader(new FileReader(file));
            String storedUser = br.readLine();
            String storedPass = br.readLine();
            br.close();

            return storedUser.equals(user) && storedPass.equals(pass);

        } catch (Exception e) {
            return false;
        }
    }




    private List<LowStockItem> lowStockChecker() {
        List<LowStockItem> lowStockItems = new ArrayList<LowStockItem>();

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String sku = (String) tableModel.getValueAt(i, 0);
            String name = (String) tableModel.getValueAt(i, 1);
            int quantity = (Integer) tableModel.getValueAt(i, 2);

            if (quantity < LOW_STOCK_THRESHOLD) {
                int restockAmount = RESTOCK_TARGET - quantity;
                String category = "General";
                lowStockItems.add(new LowStockItem(sku, name, category, quantity, restockAmount));
            }
        }

        return lowStockItems;
    }

    private static class LowStockItem {
        String sku;
        String name;
        String category;
        int quantity;
        int restockAmount;

        LowStockItem(String sku, String name, String category, int quantity, int restockAmount) {
            this.sku = sku;
            this.name = name;
            this.category = category;
            this.quantity = quantity;
            this.restockAmount = restockAmount;
        }
    }

    private class LowStockPanel extends JDialog {

        public LowStockPanel() {
            super(frame, "LOW STOCK ALERTS", true);
            setSize(700, 500);
            setLocationRelativeTo(frame);
            setLayout(new BorderLayout());
            getContentPane().setBackground(BG);

            JPanel header = new JPanel(new BorderLayout());
            header.setBackground(PANEL);
            header.setBorder(new MatteBorder(0, 0, 3, 0, LOW_STOCK_BORDER));

            JLabel title = new JLabel("CRITICAL LOW STOCK ITEMS");
            title.setForeground(LOW_STOCK_BORDER);
            title.setFont(new Font("Segoe UI", Font.BOLD, 22));
            title.setBorder(new EmptyBorder(15, 20, 15, 20));
            header.add(title);

            List<LowStockItem> lowStockItems = lowStockChecker();

            JPanel contentPanel = new JPanel();
            contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
            contentPanel.setBackground(BG);
            contentPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

            if (lowStockItems.isEmpty()) {
                JLabel noItems = new JLabel("All items are well stocked!");
                noItems.setForeground(CYAN);
                noItems.setFont(new Font("Segoe UI", Font.BOLD, 16));
                noItems.setAlignmentX(Component.CENTER_ALIGNMENT);
                contentPanel.add(Box.createVerticalGlue());
                contentPanel.add(noItems);
                contentPanel.add(Box.createVerticalGlue());
            } else {
                for (LowStockItem item : lowStockItems) {
                    contentPanel.add(createLowStockCard(item));
                    contentPanel.add(Box.createVerticalStrut(10));
                }
            }

            JScrollPane scrollPane = new JScrollPane(contentPanel);
            scrollPane.setBorder(null);
            scrollPane.getViewport().setBackground(BG);

            JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            bottomPanel.setBackground(PANEL);
            bottomPanel.setBorder(new MatteBorder(3, 0, 0, 0, CYAN));

            JButton closeBtn = createStyledButton("Close");
            closeBtn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    dispose();
                }
            });
            bottomPanel.add(closeBtn);

            add(header, BorderLayout.NORTH);
            add(scrollPane, BorderLayout.CENTER);
            add(bottomPanel, BorderLayout.SOUTH);
        }

        private JPanel createLowStockCard(LowStockItem item) {
            JPanel card = new JPanel();
            card.setLayout(new BorderLayout());
            card.setBackground(PANEL);
            card.setBorder(BorderFactory.createCompoundBorder(
                    new MatteBorder(2, 2, 2, 2, LOW_STOCK_BORDER),
                    new EmptyBorder(12, 15, 12, 15)
            ));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

            JPanel leftPanel = new JPanel();
            leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
            leftPanel.setOpaque(false);

            JLabel nameLabel = new JLabel(item.name);
            nameLabel.setForeground(TEXT);
            nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));

            JLabel skuLabel = new JLabel("SKU: " + item.sku);
            skuLabel.setForeground(MUTED);
            skuLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            JLabel categoryLabel = new JLabel("Category: " + item.category);
            categoryLabel.setForeground(MUTED);
            categoryLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            leftPanel.add(nameLabel);
            leftPanel.add(Box.createVerticalStrut(5));
            leftPanel.add(skuLabel);
            leftPanel.add(categoryLabel);

            JPanel rightPanel = new JPanel();
            rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS));
            rightPanel.setOpaque(false);

            JLabel qtyLabel = new JLabel("Current: " + item.quantity);
            qtyLabel.setForeground(LOW_STOCK_BORDER);
            qtyLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

            JLabel restockLabel = new JLabel("Restock: +" + item.restockAmount + " units");
            restockLabel.setForeground(CYAN);
            restockLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

            JLabel targetLabel = new JLabel("Target: " + RESTOCK_TARGET + " units");
            targetLabel.setForeground(MUTED);
            targetLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            rightPanel.add(qtyLabel);
            rightPanel.add(Box.createVerticalStrut(5));
            rightPanel.add(restockLabel);
            rightPanel.add(targetLabel);

            card.add(leftPanel, BorderLayout.WEST);
            card.add(rightPanel, BorderLayout.EAST);

            return card;
        }

        private JButton createStyledButton(String text) {
            JButton btn = new JButton(text);
            btn.setForeground(TEXT);
            btn.setBackground(BTN_BG);
            btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
            btn.setFocusPainted(false);
            btn.setBorder(new EmptyBorder(10, 25, 10, 25));

            btn.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    btn.setBackground(BTN_HOVER);
                }
                public void mouseExited(MouseEvent e) {
                    btn.setBackground(BTN_BG);
                }
            });

            return btn;
        }
    }

    private class LowStockCellRenderer extends DefaultTableCellRenderer {

        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {

            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            int modelRow = table.convertRowIndexToModel(row);
            int quantity = (Integer) tableModel.getValueAt(modelRow, 2);

            if (quantity < LOW_STOCK_THRESHOLD) {
                if (isSelected) {
                    c.setBackground(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 60));
                } else {
                    c.setBackground(LOW_STOCK_BG);
                }
                c.setForeground(TEXT);
                setBorder(new MatteBorder(1, 0, 1, 0, LOW_STOCK_BORDER));
            } else {
                if (isSelected) {
                    c.setBackground(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 60));
                } else {
                    c.setBackground(PANEL);
                }
                c.setForeground(TEXT);
                setBorder(null);
            }

            return c;
        }
    }

    private void toggleTheme() {
        isDarkMode = !isDarkMode;

        if (isDarkMode) {
            BG = new Color(8, 11, 15);
            PANEL = new Color(15, 18, 23);
            CYAN = new Color(0, 229, 255);
            TEXT = new Color(230, 230, 230);
            MUTED = new Color(150, 150, 160);
            SIDEBAR_BG = new Color(5, 7, 10);
            BTN_BG = new Color(12, 14, 18);
            BTN_HOVER = new Color(20, 23, 28);
            HEADER_BG = new Color(10, 12, 15);
            GLASS_BG = new Color(18, 22, 26);
            LOW_STOCK_BG = new Color(255, 50, 50, 40);
            LOW_STOCK_BORDER = new Color(255, 0, 100);
        } else {
            BG = new Color(240, 242, 245);
            PANEL = new Color(255, 255, 255);
            CYAN = new Color(0, 120, 212);
            TEXT = new Color(30, 30, 30);
            MUTED = new Color(100, 100, 110);
            SIDEBAR_BG = new Color(250, 250, 250);
            BTN_BG = new Color(245, 245, 245);
            BTN_HOVER = new Color(230, 230, 235);
            HEADER_BG = new Color(240, 240, 242);
            GLASS_BG = new Color(248, 248, 250);
            LOW_STOCK_BG = new Color(255, 200, 200, 80);
            LOW_STOCK_BORDER = new Color(220, 53, 69);
        }

        applyThemeToExistingUI();
    }
    private void applyThemeToExistingUI() {

        // Frame background
        frame.getContentPane().setBackground(BG);

        // Top Bar
        topBar.setBackground(BG);
        topBar.setBorder(new MatteBorder(0, 0, 2, 0, CYAN));

        // Sidebar
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setBorder(new MatteBorder(0, 0, 0, 2, CYAN));

        // Update all sidebar buttons
        for (Component comp : sidebar.getComponents()) {
            if (comp instanceof JButton b) {
                b.setBackground(BTN_BG);
                b.setForeground(TEXT);
            }
        }

        // Search bar
        searchField.setBackground(PANEL);
        searchField.setForeground(TEXT);
        searchField.setBorder(new MatteBorder(1,1,1,1,CYAN));
        searchField.setCaretColor(CYAN);

        // Table + Header
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setSelectionBackground(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 60));

        JTableHeader hdr = table.getTableHeader();
        hdr.setBackground(HEADER_BG);
        hdr.setForeground(CYAN);
        hdr.setBorder(new MatteBorder(0,0,2,0,CYAN));

        // Scroll pane background
        inventoryScrollPane.getViewport().setBackground(BG);
        inventoryScrollPane.setBorder(new MatteBorder(2,2,2,2,CYAN));

        // Update cell renderer colors
        table.repaint();

        frame.repaint();
        frame.revalidate();
    }




    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(BG);
        top.setBorder(new MatteBorder(0, 0, 2, 0, CYAN));

        JLabel title = new JLabel("Inventory Management System");
        title.setForeground(TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));

        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setBorder(new EmptyBorder(12,18,12,18));
        left.add(title);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);

        searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(340, 34));
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        searchField.setBorder(new MatteBorder(1,1,1,1, CYAN));
        searchField.setBackground(PANEL);
        searchField.setForeground(TEXT);
        searchField.setCaretColor(CYAN);

        center.add(searchField, BorderLayout.CENTER);

        // Logout button
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(12,18,12,18));

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setForeground(TEXT);
        logoutBtn.setBackground(new Color(220, 53, 69));
        logoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorder(new EmptyBorder(8, 20, 8, 20));

        logoutBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                logoutBtn.setBackground(new Color(200, 35, 51));
            }
            public void mouseExited(MouseEvent e) {
                logoutBtn.setBackground(new Color(220, 53, 69));
            }
        });

        logoutBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                logout();
            }
        });

        right.add(logoutBtn);

        top.add(left, BorderLayout.WEST);
        top.add(center, BorderLayout.CENTER);
        top.add(right, BorderLayout.EAST);

        return top;
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(frame,
                "Are you sure you want to logout?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            saveUserInventory();
            frame.dispose();
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    if (showLoginDialog()) {
                        new InventoryManagementSystem().showUI();
                    } else {
                        System.exit(0);
                    }
                }
            });
        }
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setPreferredSize(new Dimension(210, 0));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDEBAR_BG);
        side.setBorder(new MatteBorder(0, 0, 0, 2, CYAN));

        side.add(Box.createVerticalStrut(10));
        side.add(sideButton("+ Add", new Runnable() { public void run() { addItem(); } }));
        side.add(sideButton("Edit", new Runnable() { public void run() { editItem(); } }));
        side.add(sideButton("Delete", new Runnable() { public void run() { deleteItem(); } }));
        side.add(sideButton("Increase", new Runnable() { public void run() { increaseQuantity(); } }));
        side.add(sideButton("Decrease", new Runnable() { public void run() { decreaseQuantity(); } }));
        side.add(Box.createVerticalStrut(5));

        JButton lowStockBtn = sideButton("Low Stock", new Runnable() { public void run() { showLowStockAlert(); } });
        side.add(lowStockBtn);

        side.add(Box.createVerticalStrut(5));
        side.add(sideButton("Save", new Runnable() { public void run() { saveData(); } }));
        side.add(sideButton("Load", new Runnable() { public void run() { loadData(); } }));
        side.add(sideButton("Export CSV", new Runnable() { public void run() { exportCSV(); } }));
        side.add(sideButton("Import CSV", new Runnable() { public void run() { importCSV(); } }));
        side.add(Box.createVerticalStrut(10));
        side.add(sideButton("Activity Log", new Runnable() { public void run() { showActivityLog(); } }));
        side.add(sideButton("Theme", new Runnable() { public void run() { toggleTheme(); } }));
        side.add(Box.createVerticalGlue());

        return side;
    }

    private JButton sideButton(String label, final Runnable action) {
        JButton b = new JButton(label);
        b.setForeground(TEXT);
        b.setBackground(BTN_BG);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setMaximumSize(new Dimension(180, 40));
        b.setBorder(new EmptyBorder(10, 15, 10, 15));

        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                b.setBackground(BTN_HOVER);
            }
            public void mouseExited(MouseEvent e) {
                b.setBackground(BTN_BG);
            }
        });

        b.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
        return b;
    }

    private void showLowStockAlert() {
        LowStockPanel alertPanel = new LowStockPanel();
        alertPanel.setVisible(true);
        logAction("Viewed Low Stock Report.");
    }

    private JScrollPane inventoryScrollPane;

    private JPanel buildInventory() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(14,14,14,14));

        inventoryScrollPane = new JScrollPane();
        inventoryScrollPane.setBorder(new MatteBorder(2,2,2,2,CYAN));

        p.add(inventoryScrollPane, BorderLayout.CENTER);

        return p;
    }

    private void setupTable() {
        String[] cols = {"SKU/ID","Name","Quantity","Unit Price","Reorder Level"};
        tableModel = new DefaultTableModel(cols,0) {
            public Class<?> getColumnClass(int col) {
                if (col == 2 || col == 3 || col == 4) return Integer.class;
                return String.class;
            }
        };

        table = new JTable(tableModel);
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setRowHeight(32);
        table.setGridColor(new Color(0,0,0,0));
        table.setShowGrid(false);
        table.setSelectionBackground(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 60));
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);

        LowStockCellRenderer renderer = new LowStockCellRenderer();
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        JTableHeader hdr = table.getTableHeader();

        hdr.setBackground(HEADER_BG);
        hdr.setForeground(CYAN);
        hdr.setBorder(new MatteBorder(0,0,2,0,CYAN));

        inventoryScrollPane.setViewportView(table);

        TableRowSorter<TableModel> sorter = new TableRowSorter<TableModel>(tableModel);
        table.setRowSorter(sorter);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void apply() {
                String key = searchField.getText().trim();
                if (key.isEmpty()) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(key)));
                }
            }
            public void changedUpdate(DocumentEvent e) {}
            public void insertUpdate(DocumentEvent e) { apply(); }
            public void removeUpdate(DocumentEvent e) { apply(); }
        });

        updateStats();
    }

    private void updateStats() {
        lblTotal.setText("" + tableModel.getRowCount());

        int lowStock = 0;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            int qty = (Integer) tableModel.getValueAt(i, 2);
            if (qty < LOW_STOCK_THRESHOLD) lowStock++;
        }
        lblLow.setText("" + lowStock);

        lblSales.setText("Rs 7820");
        lblCats.setText("5");
    }

    private void addItem() {
        JTextField skuField = new JTextField();
        JTextField nameField = new JTextField();
        JTextField qtyField = new JTextField();
        JTextField priceField = new JTextField();
        JTextField reorderField = new JTextField();

        Object[] message = {
                "SKU/ID:", skuField,
                "Name:", nameField,
                "Quantity:", qtyField,
                "Unit Price:", priceField,
                "Reorder Level:", reorderField
        };

        int option = JOptionPane.showConfirmDialog(frame, message, "Add New Item", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                String sku = skuField.getText().trim();
                String name = nameField.getText().trim();
                int qty = Integer.parseInt(qtyField.getText().trim());
                int price = Integer.parseInt(priceField.getText().trim());
                int reorder = Integer.parseInt(reorderField.getText().trim());

                if (sku.isEmpty() || name.isEmpty()) {
                    JOptionPane.showMessageDialog(frame, "SKU and Name cannot be empty!");
                    return;
                }

                tableModel.addRow(new Object[]{sku, name, qty, price, reorder});
                logAction("Added item: " + sku + " (" + name + ")");
                updateStats();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Invalid number format!");
            }
        }
    }

    private void editItem() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(frame, "Please select an item to edit!");
            return;
        }

        int modelRow = table.convertRowIndexToModel(row);

        JTextField skuField = new JTextField((String) tableModel.getValueAt(modelRow, 0));
        JTextField nameField = new JTextField((String) tableModel.getValueAt(modelRow, 1));
        JTextField qtyField = new JTextField(tableModel.getValueAt(modelRow, 2).toString());
        JTextField priceField = new JTextField(tableModel.getValueAt(modelRow, 3).toString());
        JTextField reorderField = new JTextField(tableModel.getValueAt(modelRow, 4).toString());

        Object[] message = {
                "SKU/ID:", skuField,
                "Name:", nameField,
                "Quantity:", qtyField,
                "Unit Price:", priceField,
                "Reorder Level:", reorderField
        };

        int option = JOptionPane.showConfirmDialog(frame, message, "Edit Item", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                tableModel.setValueAt(skuField.getText().trim(), modelRow, 0);
                tableModel.setValueAt(nameField.getText().trim(), modelRow, 1);
                tableModel.setValueAt(Integer.parseInt(qtyField.getText().trim()), modelRow, 2);
                tableModel.setValueAt(Integer.parseInt(priceField.getText().trim()), modelRow, 3);
                tableModel.setValueAt(Integer.parseInt(reorderField.getText().trim()), modelRow, 4);
                updateStats();
                table.repaint();
                logAction("Edited item: " + skuField.getText().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Invalid number format!");
            }
        }
    }

    private void deleteItem() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(frame, "Please select an item to delete!");
            return;
        }

        int modelRow = table.convertRowIndexToModel(row);
        int confirm = JOptionPane.showConfirmDialog(frame, "Are you sure you want to delete this item?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            tableModel.removeRow(modelRow);
            updateStats();
            logAction("Deleted item: " + tableModel.getValueAt(modelRow, 1));
        }
    }

    private void increaseQuantity() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(frame, "Please select an item!");
            return;
        }

        int modelRow = table.convertRowIndexToModel(row);
        String input = JOptionPane.showInputDialog(frame, "Enter quantity to add:", "1");
        if (input != null) {
            try {
                int increase = Integer.parseInt(input.trim());
                int current = (Integer) tableModel.getValueAt(modelRow, 2);
                tableModel.setValueAt(current + increase, modelRow, 2);
                updateStats();
                table.repaint();
                logAction("Increased stock of: " + tableModel.getValueAt(modelRow, 1) + " by +" + increase);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Invalid number!");
            }
        }
    }

    private void decreaseQuantity() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(frame, "Please select an item!");
            return;
        }

        int modelRow = table.convertRowIndexToModel(row);
        String input = JOptionPane.showInputDialog(frame, "Enter quantity to remove:", "1");
        if (input != null) {
            try {
                int decrease = Integer.parseInt(input.trim());
                int current = (Integer) tableModel.getValueAt(modelRow, 2);
                tableModel.setValueAt(Math.max(0, current - decrease), modelRow, 2);
                updateStats();
                table.repaint();
                logAction("Decreased stock of: " + tableModel.getValueAt(modelRow, 1) + " by -" + decrease);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Invalid number!");
            }
        }
    }

    private void saveData() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Data Files (*.dat)", "dat"));
        if (fc.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {
            try {
                ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(new File(DATA_DIR, currentUser + ".dat")));
                int rows = tableModel.getRowCount();
                int cols = tableModel.getColumnCount();
                oos.writeInt(rows);
                oos.writeInt(cols);
                for (int i = 0; i < rows; i++) {
                    for (int j = 0; j < cols; j++) {
                        oos.writeObject(tableModel.getValueAt(i, j));
                    }
                }
                oos.close();
                JOptionPane.showMessageDialog(frame, "Data saved successfully!");
                logAction("Saved data to file.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(frame, "Error saving data: " + ex.getMessage());
            }
        }
    }

    private void loadData() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Data Files (*.dat)", "dat"));
        if (fc.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            try {
                ObjectInputStream ois = new ObjectInputStream(new FileInputStream(fc.getSelectedFile()));
                int rows = ois.readInt();
                int cols = ois.readInt();
                tableModel.setRowCount(0);
                for (int i = 0; i < rows; i++) {
                    Object[] row = new Object[cols];
                    for (int j = 0; j < cols; j++) {
                        row[j] = ois.readObject();
                    }
                    tableModel.addRow(row);
                }
                ois.close();
                updateStats();
                table.repaint();
                JOptionPane.showMessageDialog(frame, "Data loaded successfully!");
                logAction("Loaded data from file.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Error loading data: " + ex.getMessage());
            }
        }
    }

    private void exportCSV() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        if (fc.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION) {

            File file = fc.getSelectedFile();

            // IMPORTANT FIX: Ensure .csv extension
            if (!file.getName().toLowerCase().endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }

            try {
                PrintWriter pw = new PrintWriter(file);

                // Write header
                for (int i = 0; i < tableModel.getColumnCount(); i++) {
                    pw.print(tableModel.getColumnName(i));
                    if (i < tableModel.getColumnCount() - 1) pw.print(",");
                }
                pw.println();

                // Write rows
                for (int i = 0; i < tableModel.getRowCount(); i++) {
                    for (int j = 0; j < tableModel.getColumnCount(); j++) {
                        pw.print(tableModel.getValueAt(i, j));
                        if (j < tableModel.getColumnCount() - 1) pw.print(",");
                    }
                    pw.println();
                }

                pw.close();
                JOptionPane.showMessageDialog(frame, "CSV exported to:\n" + file.getAbsolutePath());
                logAction("Exported CSV: " + file.getName());

            } catch (IOException ex) {
                JOptionPane.showMessageDialog(frame, "Error exporting CSV: " + ex.getMessage());
            }
        }
    }


    private void importCSV() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (fc.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            try {
                BufferedReader br = new BufferedReader(new FileReader(fc.getSelectedFile()));
                tableModel.setRowCount(0);
                String line = br.readLine(); // Skip header
                int successCount = 0;
                int errorCount = 0;

                while ((line = br.readLine()) != null) {
                    try {
                        String[] parts = line.split(",");
                        if (parts.length >= 5) {
                            Object[] row = new Object[5];
                            row[0] = parts[0].trim();
                            row[1] = parts[1].trim();

                            // Parse numeric values, removing any quotes or extra whitespace
                            String qtyStr = parts[2].trim().replace("\"", "");
                            String priceStr = parts[3].trim().replace("\"", "");
                            String reorderStr = parts[4].trim().replace("\"", "");

                            row[2] = Integer.parseInt(qtyStr);
                            row[3] = Integer.parseInt(priceStr);
                            row[4] = Integer.parseInt(reorderStr);

                            tableModel.addRow(row);
                            successCount++;
                        }
                    } catch (NumberFormatException nfe) {
                        errorCount++;
                        // Continue processing other rows
                    }
                }
                br.close();
                updateStats();
                table.repaint();
                logAction("Imported CSV with " + successCount + " items.");


                if (errorCount > 0) {
                    JOptionPane.showMessageDialog(frame,
                            "CSV imported with warnings!\nSuccessful: " + successCount +
                                    "\nSkipped (invalid format): " + errorCount);
                } else {
                    JOptionPane.showMessageDialog(frame,
                            "CSV imported successfully!\nTotal items: " + successCount);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(frame, "Error importing CSV: " + ex.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        USER_DIR.mkdirs();
        DATA_DIR.mkdirs();
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                if (showLoginDialog()) {
                    new InventoryManagementSystem().showUI();
                } else {
                    System.exit(0);
                }
            }
        });
    }
}