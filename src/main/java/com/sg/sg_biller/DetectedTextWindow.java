package com.sg.sg_biller;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class DetectedTextWindow extends JFrame {
    
    private JTextArea jTextAreaRaw;
    private JTable jTable1;
    private JButton jButton1;
    private DefaultTableModel tableModel;
    
    public DetectedTextWindow() {
        initComponents();
        setupTable();
    }
    
    private void initComponents() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setTitle("Detected Text");
        
        // Create main split pane
        JSplitPane jSplitPane1 = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        jSplitPane1.setDividerLocation(150);
        jSplitPane1.setResizeWeight(0.4);
        
        // Create left panel with text area
        JScrollPane jScrollPane1 = new JScrollPane();
        jTextAreaRaw = new JTextArea();
        jTextAreaRaw.setEditable(false);
        jTextAreaRaw.setColumns(20);
        jTextAreaRaw.setRows(5);
        jScrollPane1.setViewportView(jTextAreaRaw);
        
        // Create right panel with table and button
        JPanel rightPanel = new JPanel(new BorderLayout());
        
        JScrollPane jScrollPane3 = new JScrollPane();
        jTable1 = new JTable();
        jScrollPane3.setViewportView(jTable1);
        
        jButton1 = new JButton("Cash");
        jButton1.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                jButton1ActionPerformed(e);
            }
        });
        
        rightPanel.add(jScrollPane3, BorderLayout.CENTER);
        rightPanel.add(jButton1, BorderLayout.SOUTH);
        
        jSplitPane1.setLeftComponent(jScrollPane1);
        jSplitPane1.setRightComponent(rightPanel);
        
        setLayout(new BorderLayout());
        add(jSplitPane1, BorderLayout.CENTER);
        
        setPreferredSize(new Dimension(600, 400));
        pack();
    }
    
    private void setupTable() {
        // Create table model with columns: Product_id, Name, Price
        String[] columnNames = {"Product_id", "Name", "Price"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table read-only
            }
        };
        jTable1.setModel(tableModel);
    }
    
    public void setText(String text) {
        if (jTextAreaRaw != null) {
            jTextAreaRaw.setText(text);
        }
    }
    
    public void setProduct(Product product) {
        if (tableModel != null && product != null) {
            // Add product data to table without clearing existing rows
            Object[] rowData = {
                product.getId(),
                product.getName(),
                product.getPrice()
            };
            tableModel.addRow(rowData);
        }
    }
    
    public void clearTable() {
        if (tableModel != null) {
            tableModel.setRowCount(0);
        }
    }
    
    public void clearText() {
        if (jTextAreaRaw != null) {
            jTextAreaRaw.setText("");
        }
    }
    
    private void jButton1ActionPerformed(ActionEvent evt) {
        // Handle cash button action
        JOptionPane.showMessageDialog(this, "Cash payment processed!", "Payment", JOptionPane.INFORMATION_MESSAGE);
        // Clear the table after payment
        clearTable();
        clearText();
    }
}
