package com.udacity.catpoint.securityservice.service;

import com.udacity.catpoint.imageservice.service.ImageInterface;
import com.udacity.catpoint.securityservice.application.StatusListener;
import com.udacity.catpoint.securityservice.data.AlarmStatus;
import com.udacity.catpoint.securityservice.data.ArmingStatus;
import com.udacity.catpoint.securityservice.data.SecurityRepository;
import com.udacity.catpoint.securityservice.data.Sensor;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

/**
 * Service that receives information about changes to the security system. Responsible for
 * forwarding updates to the repository and making any decisions about changing the system state.
 *
 * This is the class that should contain most of the business logic for our system, and it is the
 * class you will be writing unit tests for.
 */
public class SecurityService {

    private final ImageInterface imageService;
    private final SecurityRepository securityRepository;
    private final Set<StatusListener> statusListeners = new HashSet<>();

    /**
     * Tracks whether the last processed image contained a cat.
     * Used to satisfy the requirement: if the system is armed-home while a cat is detected,
     * the system should go into ALARM.
     */
    private boolean catRecentlyDetected = false;

    public SecurityService(SecurityRepository securityRepository, ImageInterface imageService) {
        this.securityRepository = securityRepository;
        this.imageService = imageService;
    }

    /**
     * Sets the current arming status for the system. Changing the arming status
     * may update the alarm status.
     * @param armingStatus new arming status
     */
    public void setArmingStatus(ArmingStatus armingStatus) {
        if (armingStatus == ArmingStatus.DISARMED) {
            // Disarm: clear alarm + cat flag. DO NOT reset sensors here.
            setAlarmStatus(AlarmStatus.NO_ALARM);
            catRecentlyDetected = false;
        } else {
            // Arm (HOME or AWAY): reset all active sensors to inactive.
            Set<Sensor> currentSensors = new HashSet<>(securityRepository.getSensors());
            for (Sensor sensor : currentSensors) {
                if (sensor.getActive()) {
                    sensor.setActive(false);
                    securityRepository.updateSensor(sensor);
                }
            }
            statusListeners.forEach(StatusListener::sensorStatusChanged);

            if (armingStatus == ArmingStatus.ARMED_HOME && catRecentlyDetected) {
                setAlarmStatus(AlarmStatus.ALARM);
            }
        }

        securityRepository.setArmingStatus(armingStatus);
    }

    /**
     * Internal method that handles alarm status changes based on whether
     * the camera currently shows a cat.
     * @param cat True if a cat is detected, otherwise false.
     */
    private void catDetected(Boolean cat) {
        catRecentlyDetected = cat;

        // If cat detected while armed-home → ALARM.
        if (cat && getArmingStatus() == ArmingStatus.ARMED_HOME) {
            setAlarmStatus(AlarmStatus.ALARM);
        }

        // If no cat and all sensors are inactive → NO_ALARM.
        if (!cat && securityRepository.getSensors().stream().noneMatch(Sensor::getActive)) {
            setAlarmStatus(AlarmStatus.NO_ALARM);
        }

        statusListeners.forEach(sl -> sl.catDetected(cat));
    }

    /**
     * Register the StatusListener for alarm system updates from within the SecurityService.
     * @param statusListener listener to add
     */
    public void addStatusListener(StatusListener statusListener) {
        statusListeners.add(statusListener);
    }

    public void removeStatusListener(StatusListener statusListener) {
        statusListeners.remove(statusListener);
    }

    /**
     * Change the alarm status of the system and notify all listeners.
     * @param status new alarm status
     */
    public void setAlarmStatus(AlarmStatus status) {
        securityRepository.setAlarmStatus(status);
        statusListeners.forEach(sl -> sl.notify(status));
    }

    /**
     * Internal method for updating the alarm status when a sensor has been activated.
     */
    private void handleSensorActivated() {
        if (securityRepository.getArmingStatus() == ArmingStatus.DISARMED) {
            // No alarm changes when disarmed
            return;
        }
        switch (securityRepository.getAlarmStatus()) {
            case NO_ALARM -> setAlarmStatus(AlarmStatus.PENDING_ALARM);
            case PENDING_ALARM -> setAlarmStatus(AlarmStatus.ALARM);
            default -> {
                // ALARM remains ALARM – no change
            }
        }
    }

    /**
     * Internal method for updating the alarm status when a sensor has been deactivated.
     */
    private void handleSensorDeactivated() {
        if (securityRepository.getAlarmStatus() == AlarmStatus.PENDING_ALARM &&
                securityRepository.getSensors().stream().noneMatch(Sensor::getActive)) {
            setAlarmStatus(AlarmStatus.NO_ALARM);
        }
    }

    /**
     * Change the activation status for the specified sensor and update alarm status if necessary.
     * @param sensor sensor to update
     * @param active new activation state
     */
    public void changeSensorActivationStatus(Sensor sensor, Boolean active) {

        AlarmStatus currentAlarmStatus = securityRepository.getAlarmStatus();

        // If the system is already in ALARM, sensor activity should not change the alarm state.
        if (currentAlarmStatus == AlarmStatus.ALARM) {
            sensor.setActive(active);
            securityRepository.updateSensor(sensor);
            statusListeners.forEach(StatusListener::sensorStatusChanged);
            return;
        }

        if (currentAlarmStatus == null) {
            currentAlarmStatus = AlarmStatus.NO_ALARM;
        }

        boolean wasActive = sensor.getActive();

        // Update sensor state in memory and repository before evaluating other sensors
        sensor.setActive(active);
        securityRepository.updateSensor(sensor);

        // If a sensor is already active and is activated again while alarm is pending, go to ALARM.
        if (wasActive && active && currentAlarmStatus == AlarmStatus.PENDING_ALARM) {
            setAlarmStatus(AlarmStatus.ALARM);
        }

        // Normal activation/deactivation flows based on previous state.
        if (!wasActive && active) {
            handleSensorActivated();
        } else if (wasActive && !active) {
            handleSensorDeactivated();
        }

        statusListeners.forEach(StatusListener::sensorStatusChanged);
    }

    /**
     * Send an image to the SecurityService for processing. The securityService will use its provided
     * ImageService to analyze the image for cats and update the alarm status accordingly.
     * @param currentCameraImage image from the camera
     */
    public void processImage(BufferedImage currentCameraImage) {
        catDetected(imageService.imageContainsCat(currentCameraImage, 50.0f));
    }

    public AlarmStatus getAlarmStatus() {
        return securityRepository.getAlarmStatus();
    }

    public Set<Sensor> getSensors() {
        return securityRepository.getSensors();
    }

    public void addSensor(Sensor sensor) {
        securityRepository.addSensor(sensor);
    }

    public void removeSensor(Sensor sensor) {
        securityRepository.removeSensor(sensor);
    }

    public ArmingStatus getArmingStatus() {
        return securityRepository.getArmingStatus();
    }
}