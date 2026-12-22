package bmc.lpts;

import bmc.lpts.ui.LoginFrame;
import bmc.lpts.ui.UITheme;
import javax.swing.*;

/**
 * Application entry point.
 * Installs the global BMC UITheme (Nimbus + navy/gold palette,
 * modern fonts, striped tables, padded inputs) and launches the
 * login frame on the Swing event-dispatch thread.
 */
public class Main {
    public static void main(String[] args) {
        UITheme.install();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
