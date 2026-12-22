package xyz.bluspring.seam.tests;

import java.util.StringTokenizer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Runtime.class)
public class RedirectCasesMixin {
    @Redirect(method = "exit", at = @At(value = "INVOKE", target = "Ljava/lang/SecurityManager;checkExit(I)V"))
    private void seam$virtualReplaceNoReturn(SecurityManager instance, int status) {
        instance.checkListen(status);
        instance.checkExit(status);

        if (instance.getThreadGroup() == null) {
            instance.checkExit(status);
        }
    }

    @Redirect(method = "addShutdownHook", at = @At(value = "INVOKE", target = "Ljava/lang/System;getSecurityManager()Ljava/lang/SecurityManager;"))
    private SecurityManager seam$staticReplaceWithReturn() {
        if (System.getenv() == null)
            return null;

        return System.getSecurityManager();
    }

    @Redirect(method = "exec(Ljava/lang/String;[Ljava/lang/String;Ljava/io/File;)Ljava/lang/Process;", at = @At(value = "INVOKE", target = "Ljava/util/StringTokenizer;countTokens()I"))
    private int seam$virtualReplaceWithReturn(StringTokenizer instance) {
        if (instance.hasMoreTokens())
            return instance.countTokens();

        return 0;
    }
}
