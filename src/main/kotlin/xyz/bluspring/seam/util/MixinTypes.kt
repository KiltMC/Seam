package xyz.bluspring.seam.util

import com.llamalad7.mixinextras.expression.Definition
import com.llamalad7.mixinextras.expression.Definitions
import com.llamalad7.mixinextras.expression.Expression
import com.llamalad7.mixinextras.expression.Expressions
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import com.llamalad7.mixinextras.injector.ModifyReceiver
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.llamalad7.mixinextras.sugar.Local
import com.llamalad7.mixinextras.sugar.ref.*
import org.objectweb.asm.Type
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Overwrite
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.gen.Accessor
import org.spongepowered.asm.mixin.gen.Invoker
import org.spongepowered.asm.mixin.injection.*
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
import xyz.bluspring.seam.annotation.SeamAdded
import xyz.bluspring.seam.annotation.SeamModified

object MixinTypes {
    // Mixin annotations
    @JvmField val MIXIN: Type = Type.getType(Mixin::class.java)
    @JvmField val ACCESSOR: Type = Type.getType(Accessor::class.java)
    @JvmField val INVOKER: Type = Type.getType(Invoker::class.java)
    @JvmField val SHADOW: Type = Type.getType(Shadow::class.java)
    @JvmField val OVERWRITE: Type = Type.getType(Overwrite::class.java)
    @JvmField val INJECT: Type = Type.getType(Inject::class.java)
    @JvmField val REDIRECT: Type = Type.getType(Redirect::class.java)
    @JvmField val MODIFY_ARG: Type = Type.getType(ModifyArg::class.java)
    @JvmField val MODIFY_ARGS: Type = Type.getType(ModifyArgs::class.java)
    @JvmField val MODIFY_VARIABLE: Type = Type.getType(ModifyVariable::class.java)
    @JvmField val MODIFY_CONSTANT: Type = Type.getType(ModifyConstant::class.java)

    @JvmField val AT: Type = Type.getType(At::class.java)
    @JvmField val DESC: Type = Type.getType(Desc::class.java)
    @JvmField val NEXT: Type = Type.getType(Next::class.java)
    @JvmField val SLICE: Type = Type.getType(Slice::class.java)

    // MixinExtras annotations
    @JvmField val WRAP_OPERATION: Type = Type.getType(WrapOperation::class.java)
    @JvmField val WRAP_WITH_CONDITION: Type = Type.getType(WrapWithCondition::class.java)
    @JvmField val MODIFY_EXPRESSION_VALUE: Type = Type.getType(ModifyExpressionValue::class.java)
    @JvmField val MODIFY_RETURN_VALUE: Type = Type.getType(ModifyReturnValue::class.java)
    @JvmField val MODIFY_RECEIVER: Type = Type.getType(ModifyReceiver::class.java)
    @JvmField val WRAP_METHOD: Type = Type.getType(WrapMethod::class.java)

    @JvmField val LOCAL: Type = Type.getType(Local::class.java)
    @JvmField val EXPRESSION: Type = Type.getType(Expression::class.java)
    @JvmField val EXPRESSIONS: Type = Type.getType(Expressions::class.java)
    @JvmField val DEFINITION: Type = Type.getType(Definition::class.java)
    @JvmField val DEFINITIONS: Type = Type.getType(Definitions::class.java)

    // Mixin types used in annotations
    @JvmField val AT_SHIFT: Type = Type.getType(At.Shift::class.java)

    // MixinExtras types
    @JvmField val LOCAL_BOOLEAN_REF: Type = Type.getType(LocalBooleanRef::class.java)
    @JvmField val LOCAL_CHAR_REF: Type = Type.getType(LocalCharRef::class.java)
    @JvmField val LOCAL_BYTE_REF: Type = Type.getType(LocalByteRef::class.java)
    @JvmField val LOCAL_SHORT_REF: Type = Type.getType( LocalShortRef::class.java)
    @JvmField val LOCAL_INT_REF: Type = Type.getType(LocalIntRef::class.java)
    @JvmField val LOCAL_LONG_REF: Type = Type.getType(LocalLongRef::class.java)
    @JvmField val LOCAL_DOUBLE_REF: Type = Type.getType(LocalDoubleRef::class.java)
    @JvmField val LOCAL_FLOAT_REF: Type = Type.getType(LocalFloatRef::class.java)
    @JvmField val LOCAL_REF: Type = Type.getType(LocalRef::class.java)
    @JvmField val OPERATION: Type = Type.getType(Operation::class.java)

    // Mixin types
    @JvmField val CALLBACK_INFO: Type = Type.getType(CallbackInfo::class.java)
    @JvmField val CALLBACK_INFO_RETURNABLE: Type = Type.getType(CallbackInfoReturnable::class.java)

    // MixinExtras wrappers
    @JvmField val SUGAR_WRAPPER: Type = Type.getType("Lcom/llamalad7/mixinextras/sugar/impl/SugarWrapper;")
    @JvmField val FACTORY_REDIRECT_WRAPPER: Type = Type.getType("Lcom/llamalad7/mixinextras/wrapper/factory/FactoryRedirectWrapper;")

    // Seam annotations
    @JvmField val SEAM_MODIFIED: Type = Type.getType(SeamModified::class.java)
    @JvmField val SEAM_ADDED: Type = Type.getType(SeamAdded::class.java)
}
