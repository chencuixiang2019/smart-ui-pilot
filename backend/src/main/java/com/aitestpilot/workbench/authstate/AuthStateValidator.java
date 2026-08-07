package com.aitestpilot.workbench.authstate;

public interface AuthStateValidator {

    AuthStateValidation validate(AuthStateProfile profile, AuthStateArtifacts artifacts);
}
