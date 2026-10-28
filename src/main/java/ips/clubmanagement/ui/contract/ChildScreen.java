package ips.clubmanagement.ui.contract;

import ips.clubmanagement.model.entity.Employee;

public interface ChildScreen {
    /**
     * @return Descriptive title that states what the screen does
     */
    String getScreenTitle();

    boolean isAvailable(Employee selected);

    /**
     * What we want the screen to do when the logged in employee changes.
     * Can be left blank if no functionality is needed.
     * @param loggedInEmployee the employee that is accessing the screen
     */
    void onShow(Employee loggedInEmployee);

    void onLeave();
}