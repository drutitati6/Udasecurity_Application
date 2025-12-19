package com.udacity.catpoint.securityservice.application;

import com.udacity.catpoint.securityservice.data.ArmingStatus;
import com.udacity.catpoint.securityservice.service.SecurityService;
import com.udacity.catpoint.securityservice.service.StyleService;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;


public class ControlPanel extends JPanel {

    private SecurityService securityService;
    private Map<ArmingStatus, JButton> buttonMap;


    public ControlPanel(SecurityService securityService) {
        super();
        setLayout(new MigLayout());
        this.securityService = securityService;

        JLabel panelLabel = new JLabel("System Control");
        panelLabel.setFont(StyleService.HEADING_FONT);
        add(panelLabel, "span 3, wrap");

        // Map each arming status to a button
        buttonMap = Arrays.stream(ArmingStatus.values())
                .collect(Collectors.toMap(
                        status -> status,
                        status -> {
                            JButton b = new JButton(status.getDescription());
                            b.setOpaque(true);
                            b.setContentAreaFilled(true);
                            return b;
                        }
                ));

        // On click: set arming status and recolor buttons
        buttonMap.forEach((k, v) -> {
            v.addActionListener(e -> {
                securityService.setArmingStatus(k);
                buttonMap.forEach((status, button) -> {
                    button.setBackground(status == k ? status.getColor() : null);
                    button.repaint();
                });
            });
        });

        // Add buttons in enum order
        Arrays.stream(ArmingStatus.values()).forEach(status -> add(buttonMap.get(status)));

        // Highlight current status at startup
        ArmingStatus currentStatus = securityService.getArmingStatus();
        JButton currentButton = buttonMap.get(currentStatus);
        if (currentButton != null) {
            currentButton.setBackground(currentStatus.getColor());
            currentButton.repaint();
        }
    }
}
