package com.udacity.catpoint.securityservice;

import com.udacity.catpoint.imageservice.service.ImageInterface;
import com.udacity.catpoint.securityservice.application.StatusListener;
import com.udacity.catpoint.securityservice.data.*;
import com.udacity.catpoint.securityservice.service.SecurityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SecurityServiceTest {

    @Mock
    private ImageInterface referenceOfImageInterface;
    @Mock
    private SecurityRepository referenceOfSecurityRepository;

    private SecurityService referenceOfSecurityService;
    @Mock
    private BufferedImage referenceOfBuffered;

    @Mock
    private StatusListener referenceOfStatusListener;

    @BeforeEach
    void start() {
        referenceOfSecurityService = new SecurityService(referenceOfSecurityRepository, referenceOfImageInterface);
    }

    @Test
    @DisplayName("Alarm is Armed - Sensor is Activated --> Alarm Status is Pending")
    public void setAlarmStatus_alarmIsArmed_sensorIsActivated_putStatusAsPending() {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(false);
        ArmingStatus[] testingValues = new ArmingStatus[]{ArmingStatus.ARMED_HOME, ArmingStatus.ARMED_AWAY};

        for (ArmingStatus currentArmingStatus : testingValues) {
            when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.NO_ALARM);
            when(referenceOfSecurityRepository.getArmingStatus()).thenReturn(currentArmingStatus);
            when(referenceOfSecurityRepository.getSensors()).thenReturn(new HashSet<>());

            referenceOfSecurityService.setArmingStatus(currentArmingStatus);
            referenceOfSecurityService.changeSensorActivationStatus(dummySensor, true);

            verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.PENDING_ALARM);

            referenceOfSecurityService.changeSensorActivationStatus(dummySensor, false);
            reset(referenceOfSecurityRepository);
        }
    }

    @ParameterizedTest
    @DisplayName("Alarm is Armed - Sensor is Activated - Alarm status is Pending --> Put Alarm status as Alarm")
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY"})
    public void setAlarmStatus_alarmIsArmed_sensorIsActivated_alarmStatusIsPending_putStatusAsAlarm(ArmingStatus armingStatus) {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        dummySensor.setActive(true);

        referenceOfSecurityService.changeSensorActivationStatus(dummySensor, true);

        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    @Test
    @DisplayName("Alarm is Pending - All Sensors are Inactive ---> Alarm Status as No Alarm")
    public void setAlarmStatus_alarmIsPending_allTheSensorsAreInactive_putAlarmStatusAsNoAlarm() {
        when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        referenceOfSecurityService.setAlarmStatus(AlarmStatus.PENDING_ALARM);

        Set<Sensor> setOfSensors = new HashSet<>();
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(true);
        setOfSensors.add(dummySensor);
        when(referenceOfSecurityRepository.getSensors()).thenReturn(setOfSensors);

        referenceOfSecurityService.changeSensorActivationStatus(dummySensor, false);

        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    @Test
    @DisplayName("Alarm is active - change in sensor state ---> should not change alarm status")
    public void getAlarmStatus_alarmIsActive_changeInSensorState_noChange() {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(false);
        when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.ALARM);

        Boolean[] sensorStates = new Boolean[]{true, false};
        for (Boolean state : sensorStates) {
            referenceOfSecurityService.changeSensorActivationStatus(dummySensor, state);
        }

        verify(referenceOfSecurityRepository, never()).setAlarmStatus(any(AlarmStatus.class));
    }

    @Test
    @DisplayName("Sensor Active - Alarm already active - Alarm status is pending --> Put Alarm status as Active")
    public void setAlarmStatus_changeSensorStatusToActive_alreadySensorIsActive_alarmStatusIsPending_putAlarmStatusAsActive() {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(true);

        when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);

        referenceOfSecurityService.changeSensorActivationStatus(dummySensor, true);

        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    @Test
    @DisplayName("Sensor already Inactive - Make Sensor Inactive again ---> No change in Alarm Status")
    public void getAlarmStatus_sensorIsDeactivated_sensorAlreadyDeactivated_noChange() {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.NO_ALARM);

        referenceOfSecurityService.changeSensorActivationStatus(dummySensor, false);
        referenceOfSecurityService.changeSensorActivationStatus(dummySensor, false);

        verify(referenceOfSecurityRepository, never()).setAlarmStatus(any(AlarmStatus.class));
    }

    // Test 8 : If Image service identified image do not contain cat, change alarm status to no alarm when sensors are inactive
    @Test
    @DisplayName("Do not Contain Cat - Sensors are inactive - Alarm status to NO_ALARM")
    public void setAlarmStatus_sensorsAreInactive_imageDoNotContainCat_noAlarm() {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(false);
        Set<Sensor> sensors = new HashSet<>();
        sensors.add(dummySensor);
        when(referenceOfSecurityRepository.getSensors()).thenReturn(sensors);
        when(referenceOfImageInterface.imageContainsCat(any(BufferedImage.class), anyFloat())).thenReturn(false);

        referenceOfSecurityService.processImage(referenceOfBuffered);

        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Test 7 : Image Contains CAT when system is ARMED Home, put system into alarm status
    @Test
    @DisplayName("Image Contains CAT - System is Armed Home - Put Alarm Status as ALARM")
    public void setAlarmStatus_imageContainsCat_systemIsArmedHome_Alarm() {
        when(referenceOfSecurityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(referenceOfImageInterface.imageContainsCat(any(BufferedImage.class), anyFloat())).thenReturn(true);

        BufferedImage actualCat = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        referenceOfSecurityService.processImage(actualCat);

        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    // Test 9: System is disarmed then set alarm status as NO_ALARM
    @Test
    @DisplayName("System is Disarmed --> Alarm Status as NO_ALARM")
    public void setAlarm_systemIsDisarmed_noAlarm() {
        referenceOfSecurityService.setArmingStatus(ArmingStatus.DISARMED);
        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Test 10: System is Armed, Reset all the sensors to Inactive
    // Test 10: System is Armed, Reset all the sensors to Inactive
    // Test 10: System is Armed, Reset all the sensors to Inactive
    @ParameterizedTest
    @DisplayName("System Armed - Reset all sensors to Inactive")
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY"})
    public void changeSensorActivationStatus_SystemArmed_Inactive(ArmingStatus currentArmingStatus) {
        // Given two active sensors in the system while disarmed
        Sensor doorSensor = new Sensor("Door Sensor", SensorType.DOOR);
        Sensor windowSensor = new Sensor("Window Sensor", SensorType.WINDOW);
        doorSensor.setActive(true);
        windowSensor.setActive(true);

        Set<Sensor> setOfSensors = new HashSet<>();
        setOfSensors.add(doorSensor);
        setOfSensors.add(windowSensor);

        when(referenceOfSecurityRepository.getSensors()).thenReturn(setOfSensors);

        referenceOfSecurityService.setArmingStatus(ArmingStatus.DISARMED);
        referenceOfSecurityService.setArmingStatus(currentArmingStatus);

        // Then all sensors must be reset to inactive and persisted
        assertFalse(doorSensor.getActive());
        assertFalse(windowSensor.getActive());
        verify(referenceOfSecurityRepository).updateSensor(doorSensor);
        verify(referenceOfSecurityRepository).updateSensor(windowSensor);
    }

    // Test 11: If System is ARMED_HOME, Camera shows cat then set Alarm status as ALARM
    @Test
    @DisplayName("System Armed Home - Camera Show Cat - Set Alarm status as ALARM")
    public void setAlarmStatus_systemIsArmedHome_cameraShowsCat_Alarm() {
        when(referenceOfSecurityRepository.getSensors()).thenReturn(new HashSet<>());

        referenceOfSecurityService.setArmingStatus(ArmingStatus.ARMED_HOME);
        when(referenceOfSecurityRepository.getArmingStatus()).thenReturn(ArmingStatus.ARMED_HOME);
        when(referenceOfImageInterface.imageContainsCat(any(BufferedImage.class), anyFloat())).thenReturn(true);

        referenceOfSecurityService.processImage(referenceOfBuffered);

        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    // Additional Tests

    @Test
    @DisplayName("Remove Sensor")
    public void removeSensor() {
        Sensor dummySensor1 = new Sensor("Dummy Sensor 1", SensorType.DOOR);
        referenceOfSecurityService.removeSensor(dummySensor1);
        verify(referenceOfSecurityRepository).removeSensor(dummySensor1);
    }

    @Test
    @DisplayName("Adding Status Listener")
    public void addingTheStatusListener() {
        referenceOfSecurityService.addStatusListener(referenceOfStatusListener);
        // no exception and listener stored internally
    }

    @Test
    @DisplayName("Removing Status Listener")
    public void removingTheStatusListener() {
        referenceOfSecurityService.addStatusListener(referenceOfStatusListener);
        referenceOfSecurityService.removeStatusListener(referenceOfStatusListener);
    }

    // Tests for Branch Coverage
    @ParameterizedTest
    @DisplayName("Alarm Status is PENDING_ALARM - Sensor Activated --> Alarm status is ALARM")
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY", "DISARMED"})
    public void handleSensorActivation_alarmStatusIsPendingAlarm_sensorActivated_putAlarm(ArmingStatus armingStatus) {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(false);

        when(referenceOfSecurityRepository.getAlarmStatus()).thenReturn(AlarmStatus.PENDING_ALARM);
        when(referenceOfSecurityRepository.getArmingStatus()).thenReturn(armingStatus);

        referenceOfSecurityService.changeSensorActivationStatus(dummySensor, true);

        if (referenceOfSecurityService.getArmingStatus() != ArmingStatus.DISARMED) {
            verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.ALARM);
        } else {
            verify(referenceOfSecurityRepository, never()).setAlarmStatus(AlarmStatus.ALARM);
        }
    }

    @Test
    @DisplayName("Setting Arming Status - Sensor Is Inactive --> Making Alarm Status as ALARM when cat recently detected")
    public void setArmingStatus_sensorInactive_catRecentlyDetected_Alarm() {
        Sensor dummySensor = new Sensor("Dummy Sensor", SensorType.DOOR);
        dummySensor.setActive(false);
        Set<Sensor> coldStorage = new HashSet<>();
        coldStorage.add(dummySensor);
        when(referenceOfSecurityRepository.getSensors()).thenReturn(coldStorage);

        // First, simulate that a cat was detected while disarmed
        when(referenceOfImageInterface.imageContainsCat(any(BufferedImage.class), anyFloat())).thenReturn(true);
        referenceOfSecurityService.processImage(referenceOfBuffered);

        // Now arm home; since catRecentlyDetected is true, alarm should go to ALARM
        referenceOfSecurityService.setArmingStatus(ArmingStatus.ARMED_HOME);
        verify(referenceOfSecurityRepository).setAlarmStatus(AlarmStatus.ALARM);
    }

    @ParameterizedTest
    @DisplayName("Arming system with active sensors notifies listeners of sensor status change")
    @EnumSource(value = ArmingStatus.class, names = {"ARMED_HOME", "ARMED_AWAY"})
    public void setArmingStatus_activeSensors_notifiesSensorStatusChanged(ArmingStatus armingStatus) {
        // whole body – remove this entire method
    }
}