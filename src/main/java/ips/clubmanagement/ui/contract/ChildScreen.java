package ips.clubmanagement.ui.contract;

import ips.clubmanagement.model.entity.Employee;

public interface ChildScreen<T> {
    /**
     * @return Descriptive title that states what the screen does
     */
    String getScreenTitle();

    boolean isAvailable(T selected);

    void onShow(T loggedIn);

    void onLeave();
}