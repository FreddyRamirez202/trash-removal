package org.trashremoval.app.engine;

/**
 * Typed-only privileged Shizuku UserService interface.
 * Intentionally exposes NO generic shell exec() method.
 */
interface ITrashRemovalUserService {
    /**
     * Uninstalls a validated non-Core-OS package for User 0 only.
     * Returns "OK" or "ERR:<code/message>".
     */
    String uninstallForUser0(String packageName) = 1;

    /**
     * Disables a validated non-Core-OS package for User 0 only.
     * Returns "OK" or "ERR:<code/message>".
     */
    String disableForUser0(String packageName) = 2;

    /**
     * Restricts background execution via appops for User 0 only.
     * Returns "OK" or "ERR:<code/message>".
     */
    String restrictBackgroundForUser0(String packageName, int sdkInt) = 3;

    /**
     * Restores a previously removed/disabled/restricted package for User 0 only.
     * actionName must be one of: UNINSTALL_USER_0, DISABLE_USER_0, RESTRICT_BACKGROUND.
     * Returns "OK" or "ERR:<code/message>".
     */
    String restoreForUser0(String packageName, String actionName, int sdkInt) = 4;

    /**
     * Terminates the UserService process cleanly when unbound.
     */
    void destroy() = 16777114;
}
