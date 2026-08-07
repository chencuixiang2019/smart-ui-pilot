package com.aitestpilot.workbench.authstate;

import java.io.File;

public interface AuthStateScriptRunner {

    AuthStateScriptExecution execute(AuthStateProfile profile, File scriptFile, AuthStateArtifacts artifacts);
}
