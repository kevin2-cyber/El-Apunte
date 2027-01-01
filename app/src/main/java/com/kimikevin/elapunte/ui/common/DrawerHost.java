package com.kimikevin.elapunte.ui.common;

/**
 * What a screen may ask of the navigation drawer. MainActivity owns the drawer and
 * implements this, so fragments don't reach into its views.
 */
public interface DrawerHost {
    void openDrawer();

    /**
     * Lets the drawer be swiped open from the edge, or stops it. The notes list turns
     * this off while the search screen or selection mode is showing.
     */
    void setDrawerSwipeEnabled(boolean enabled);
}
