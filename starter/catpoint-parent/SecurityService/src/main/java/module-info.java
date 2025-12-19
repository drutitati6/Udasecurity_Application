module com.udacity.catpoint.securityservice
{
    requires com.miglayout.swing;
    requires com.google.gson;
    requires java.prefs;
    requires com.udacity.catpoint.imageservice;
    requires java.desktop;
    opens com.udacity.catpoint.securityservice.data to com.google.gson;
    requires com.google.common;

}


