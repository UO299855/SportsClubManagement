package ips.clubmanagement.ui;

import ips.clubmanagement.db.AppDatabase;

import javax.swing.*;
import java.awt.*;

public class AppSwingMain {

    private final JFrame frame;

    public static void main(String[] args) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    AppSwingMain window = new AppSwingMain();
                    window.frame.setVisible(true);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    public AppSwingMain() {
        this.frame = new JFrame();
        this.frame.setMinimumSize(new Dimension(500,200));
        this.frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setTitle("App management window");

        JPanel panel = new JPanel(new GridLayout(3, 1));
        frame.add(panel);
        addButtons(panel);
    }

    private void addButtons(JPanel panel) {
        panel.add(getResetDbButton());
        panel.add(getPopulateDb());
        panel.add(getLaunchApp());
    }

    private JButton getResetDbButton() {
        JButton button = new JButton("Reset the DB");
        button.addActionListener((event) -> {
            AppDatabase db=new AppDatabase();
            db.createDatabase(false);
        });
        return button;
    }

    private JButton getPopulateDb() {
        JButton button = new JButton("Populate the DB");
        button.addActionListener((event) -> {
            AppDatabase db=new AppDatabase();
            db.createDatabase(false);
            db.populateDatabase();
        });
        return button;
    }

    private JButton getLaunchApp() {
        JButton button = new JButton("Launch the app");
        return button;
    }
}