package bmc.lpts.ui;

import bmc.lpts.modules.StringManipulationModule;
import javax.swing.*;
import java.awt.*;

public class StringDemoPanel extends JPanel {

    private final JTextField tInput1 = new JTextField("BW-LOB-0001");
    private final JTextField tInput2 = new JTextField("BW-MAU-0002");
    private final JTextField tName = new JTextField("  Mr.   One   Gabaikitse  ");
    private final JTextField tCsv = new JTextField("FMD,  LSD , Anthrax");
    private final JTextArea taOut = new JTextArea(15, 60);

    public StringDemoPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Module 1: String Manipulation Demo");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(5, 2, 6, 6));
        form.add(new JLabel("Ear tag A:")); form.add(tInput1);
        form.add(new JLabel("Ear tag B:")); form.add(tInput2);
        form.add(new JLabel("Farmer name (raw):")); form.add(tName);
        form.add(new JLabel("Vaccinations CSV:")); form.add(tCsv);
        JButton b = new JButton("Run String Operations");
        form.add(b); form.add(new JLabel(""));
        add(form, BorderLayout.CENTER);

        taOut.setFont(new Font("Monospaced", Font.PLAIN, 12));
        taOut.setEditable(false);
        add(new JScrollPane(taOut), BorderLayout.SOUTH);

        b.addActionListener(e -> run());
    }

    private void run() {
        String a = tInput1.getText();
        String b = tInput2.getText();
        StringBuilder sb = new StringBuilder();

        sb.append("--- Concatenation ---\n");
        sb.append(StringManipulationModule.buildPaymentReference(tName.getText(), 12345)).append("\n\n");

        sb.append("--- Substring (region from ear-tag) ---\n");
        sb.append(a).append(" -> ").append(StringManipulationModule.parseEarTagRegion(a)).append('\n');
        sb.append(b).append(" -> ").append(StringManipulationModule.parseEarTagRegion(b)).append("\n\n");

        sb.append("--- Modify (clean farmer name) ---\n");
        sb.append("Raw : '").append(tName.getText()).append("'\n");
        sb.append("Clean: '").append(StringManipulationModule.cleanFarmerName(tName.getText())).append("'\n\n");

        sb.append("--- Comparison (").append(a).append(" vs ").append(b).append(") ---\n");
        sb.append(StringManipulationModule.compareEarTags(a, b)).append('\n');

        sb.append("--- Pattern check (matches) ---\n");
        sb.append(a).append(" valid? ").append(StringManipulationModule.isValidEarTag(a)).append('\n');
        sb.append("ABC valid? ").append(StringManipulationModule.isValidEarTag("ABC")).append("\n\n");

        sb.append("--- Splitting / Joining ---\n");
        String[] vacs = StringManipulationModule.splitVaccinations(tCsv.getText());
        for (int i = 0; i < vacs.length; i++) sb.append("  [").append(i).append("] ").append(vacs[i]).append('\n');
        sb.append("Joined: ").append(StringManipulationModule.joinVaccinations(vacs)).append("\n\n");

        sb.append("--- Formatted payment line ---\n");
        sb.append(StringManipulationModule.formatPaymentLine(
                StringManipulationModule.cleanFarmerName(tName.getText()), 12450.75)).append('\n');

        taOut.setText(sb.toString());
    }
}
