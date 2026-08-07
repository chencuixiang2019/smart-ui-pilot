package com.aitestpilot.workbench.authstate;

import java.io.File;

public class AuthStateArtifacts {

    private final File storageState;
    private final File sessionState;

    public AuthStateArtifacts(File storageState, File sessionState) {
        this.storageState = storageState;
        this.sessionState = sessionState;
    }

    public File getStorageState() {
        return storageState;
    }

    public File getSessionState() {
        return sessionState;
    }
}
