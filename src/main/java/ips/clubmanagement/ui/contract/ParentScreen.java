package ips.clubmanagement.ui.contract;

public interface ParentScreen {
    /**
     * 'Children' (next) screens can call this method to return to the previous 'parent' screen
     */
    public void backToParent();


    public void registerScreen(AbstractReturnScreen screen);
}