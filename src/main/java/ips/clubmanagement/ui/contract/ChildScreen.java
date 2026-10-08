package ips.clubmanagement.ui.contract;

import ips.clubmanagement.model.entity.Employee;

public interface ChildScreen {
    /**
     * @return Descriptive title that states what the screen does
     */
    public String getScreenTitle();

    /**
     * What we want the screen to do when the logged in employee changes.
     * Can be left blank if no functionality is needed.
     * @param loggedInEmployee the employee that is accessing the screen
     */
    public void onShow(Employee loggedInEmployee);
}