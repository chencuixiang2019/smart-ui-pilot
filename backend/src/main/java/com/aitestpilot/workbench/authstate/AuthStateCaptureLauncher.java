package com.aitestpilot.workbench.authstate;

public interface AuthStateCaptureLauncher {

    AuthStateCaptureLaunch launch(AuthStateProfile profile, AuthStateArtifacts artifacts);

    void stop(String profileId);
}
