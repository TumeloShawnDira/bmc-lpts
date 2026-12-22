package bmc.lpts.ui;

import bmc.lpts.modules.RegexModule;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;

public class RegexDemoPanel extends JPanel {

    private final JTextField tTag = new JTextField("BW-LOB-0001");
    private final JTextField tPhone = new JTextField("+26771234567");
    private final JTextField tEmail = new JTextField("one@bmc.bw");
    private final JTextField tPw = new JTextField("Strong1Pass");
    private final JTextArea taText = new JTextArea(
            "Payments processed: BMC-1714230000001 and BMC-1714230000002. "
            + "Contact farmer at +26771234567 or +26772345678 for receipts.", 4, 50);
    private final JTextArea taOut = new JTextArea(12, 60);

    public RegexDemoPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setBackground(Color.WHITE);

        JLabel title = new JLabel("Module 2: Regular Expressions Demo");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(new Color(33, 64, 95));
        add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(6, 2, 6, 6));
        form.add(new JLabel("Ear tag:")); form.add(tTag);
        form.add(new JLabel("Phone:"));   form.add(tPhone);
        form.add(new JLabel("Email:"));   form.add(tEmail);
        form.add(new JLabel("Password:")); form.add(tPw);
        form.add(new JLabel("Free text (search/replace):")); form.add(new JScrollPane(taText));
        JButton b = new JButton("Run Regex Operations");
        form.add(b); form.add(new JLabel(""));
        add(form, BorderLayout.CENTER);

        taOut.setEditable(false);
        taOut.setFont(new Font("Monospaced", Font.PLAIN, 12));
        add(new JScrollPane(taOut), BorderLayout.SOUTH);

        b.addActionListener(e -> run());
    }

    private void run() {
        StringBuilder sb = new StringBuilder();

        sb.append("--- Validation ---\n");
        sb.append("Ear-tag valid? ").append(RegexModule.isValidEarTag(tTag.getText().trim())).append('\n');
        sb.append("Phone valid?   ").append(RegexModule.isValidBotswanaPhone(tPhone.getText().trim())).append('\n');
        sb.append("Email valid?   ").append(RegexModule.isValidEmail(tEmail.getText().trim())).append('\n');
        sb.append("Strong pwd?    ").append(RegexModule.isStrongPassword(tPw.getText().trim())).append("\n\n");

        sb.append("--- Extract (capture group) ---\n");
        sb.append("Region from ").append(tTag.getText()).append(" = ")
          .append(RegexModule.extractRegion(tTag.getText().trim())).append("\n\n");

        sb.append("--- Character classes ---\n");
        int[] stats = RegexModule.characterStats(taText.getText());
        sb.append("digits=").append(stats[0])
          .append(" letters=").append(stats[1])
          .append(" whitespace=").append(stats[2]).append("\n\n");

        sb.append("--- Search (find all payment refs) ---\n");
        for (String r : RegexModule.findAllPaymentReferences(taText.getText()))
            sb.append("  -> ").append(r).append('\n');
        sb.append('\n');

        sb.append("--- Splitting on multiple delimiters ---\n");
        String[] parts = RegexModule.splitOnAnyDelimiter("FMD,LSD;Anthrax|Brucellosis Rabies");
        for (String p : parts) sb.append("  [").append(p).append(']');
        sb.append("\n\n");

        sb.append("--- Search & replace within a list (redact phones) ---\n");
        List<String> lines = Arrays.asList(
                "Farmer One: +26771234567",
                "Farmer Two: +26772345678",
                "Note: please verify");
        for (String line : RegexModule.redactPhonesInList(lines)) sb.append(line).append('\n');

        taOut.setText(sb.toString());
    }
}
