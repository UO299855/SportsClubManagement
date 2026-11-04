package ips.clubmanagement.ui.contract;

public interface ParentScreen<T> {
    /**
     * 'Children' (next) screens can call this method to return to the previous 'parent' screen
     */
    void backToParent();


    void registerScreen(AbstractReturnScreen<T> screen);
}