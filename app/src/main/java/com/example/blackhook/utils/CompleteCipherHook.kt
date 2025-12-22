package com.example.blackhook.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import com.example.blackhook.utils.CompleteCipherProvider.Companion.AUTHORITY
import com.example.blackhook.utils.CompleteCryptoUtils.analyzeBytes
import com.example.blackhook.utils.CompleteCryptoUtils.bytesToHex
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.security.Key
import java.security.PrivateKey
import java.security.PublicKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.security.cert.Certificate

object CompleteCipherHook {

    const val PROVIDER_URI = "com.example.blackhook.cipher.provider/cipher_ops"

    private val cipherStates = mutableMapOf<Any, CipherState>()

    fun initializeCompleteCipherHooks(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        try {
            val cipherClass = XposedHelpers.findClass("javax.crypto.Cipher", lpparam.classLoader)

            // Hook Cipher.getInstance - ALL variants
            hookGetInstance(cipherClass, lpparam)

            // Hook ALL init methods
            hookAllInitMethods(cipherClass, lpparam, context)

            // Hook execution methods
            hookDoFinalMethods(cipherClass, lpparam, context)
//            hookUpdateMethods(cipherClass, lpparam, context)

            // Hook key generation
            hookKeyGenerator(lpparam)
            hookKeyPairGenerator(lpparam)

            // Hook SecretKeySpec and KeySpec
//            hookSecretKeySpec(lpparam)
            hookKeySpec(lpparam)

            XposedBridge.log("Complete Cipher hooks initialized for: ${lpparam.packageName}")
        } catch (e: Throwable) {
            XposedBridge.log("Error initializing complete cipher hooks: ${e.message}")
        }
    }

    private fun hookGetInstance(cipherClass: Class<*>, lpparam: XC_LoadPackage.LoadPackageParam) {
        // getInstance(String transformation)
        XposedHelpers.findAndHookMethod(
            cipherClass, "getInstance",
            String::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val transformation = param.args[0] as String
                    val cipher = param.result

                    val state = parseTransformation(transformation)
                    cipherStates[cipher] = state

                    XposedBridge.log("Cipher.getInstance: $transformation")
                }
            }
        )
    }

    fun parseTransformation(transformation: String): CipherState {
        val state = CipherState()
        state.algorithm = transformation


        val parts = transformation.split("/")
        if (parts.isNotEmpty()) {
            state.keyAlgorithm = parts[0]
            state.isRSA = parts[0].equals("RSA", ignoreCase = true)
        }
        if (parts.size > 1) {
            state.mode = parts[1]
        }
        if (parts.size > 2) {
            state.padding = parts[2]
        }

        return state
    }

    private fun hookAllInitMethods(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        // init(int opmode, Key key)
        hookInit_OpMode_Key(cipherClass, lpparam, context)

        // init(int opmode, Certificate certificate)
//        hookInit_OpMode_Certificate(cipherClass, lpparam, context)

        // init(int opmode, Key key, SecureRandom random)
        hookInit_OpMode_Key_SecureRandom(cipherClass, lpparam, context)

        // init(int opmode, Certificate certificate, SecureRandom random)
//        hookInit_OpMode_Certificate_SecureRandom(cipherClass, lpparam, context)

        // init(int opmode, Key key, AlgorithmParameterSpec params)
        hookInit_OpMode_Key_AlgorithmParameterSpec(cipherClass, lpparam, context)

        // init(int opmode, Key key, AlgorithmParameterSpec params, SecureRandom random)
        hookInit_OpMode_Key_AlgorithmParameterSpec_SecureRandom(cipherClass, lpparam, context)

        // init(int opmode, Key key, AlgorithmParameters params)
        hookInit_OpMode_Key_AlgorithmParameters(cipherClass, lpparam, context)

        // init(int opmode, Key key, AlgorithmParameters params, SecureRandom random)
        hookInit_OpMode_Key_AlgorithmParameters_SecureRandom(cipherClass, lpparam, context)
    }

    private fun hookInit_OpMode_Key(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Key::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key

                        updateCipherState(cipher, opmode, key, null, null)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, key): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookInit_OpMode_Certificate(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Certificate::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val certificate = param.args[1] as Certificate
                        val publicKey = certificate.publicKey

                        updateCipherState(cipher, opmode, publicKey, null, null)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, certificate): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookInit_OpMode_Key_SecureRandom(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Key::class.java,
            java.security.SecureRandom::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val random = param.args[2] as java.security.SecureRandom

                        updateCipherState(cipher, opmode, key, null, random)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, key, random): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookInit_OpMode_Certificate_SecureRandom(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Certificate::class.java,
            java.security.SecureRandom::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val certificate = param.args[1] as Certificate
                        val random = param.args[2] as java.security.SecureRandom
                        val publicKey = certificate.publicKey

                        updateCipherState(cipher, opmode, publicKey, null, random)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, cert, random): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookInit_OpMode_Key_AlgorithmParameterSpec(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Key::class.java,
            java.security.spec.AlgorithmParameterSpec::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val paramSpec = param.args[2]

                        updateCipherState(cipher, opmode, key, paramSpec, null)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, key, params): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookInit_OpMode_Key_AlgorithmParameterSpec_SecureRandom(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Key::class.java,
            java.security.spec.AlgorithmParameterSpec::class.java,
            java.security.SecureRandom::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val paramSpec = param.args[2]
                        val random = param.args[3] as java.security.SecureRandom

                        updateCipherState(cipher, opmode, key, paramSpec, random)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, key, params, random): ${e.message}")
                    }
                }
            }
        )
    }


    private fun hookInit_OpMode_Key_AlgorithmParameters(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Key::class.java,
            java.security.AlgorithmParameters::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val params = param.args[2] as java.security.AlgorithmParameters

                        // Extract parameter spec from AlgorithmParameters
                        val paramSpec = try {
                            params.getParameterSpec(IvParameterSpec::class.java)
                        } catch (e: Exception) {
                            try {
                                params.getParameterSpec(GCMParameterSpec::class.java)
                            } catch (e2: Exception) {
                                null
                            }
                        }

                        updateCipherState(cipher, opmode, key, paramSpec, null)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, key, algorithmParams): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookInit_OpMode_Key_AlgorithmParameters_SecureRandom(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        XposedHelpers.findAndHookMethod(
            cipherClass, "init",
            Int::class.javaPrimitiveType,
            Key::class.java,
            java.security.AlgorithmParameters::class.java,
            java.security.SecureRandom::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val cipher = param.thisObject
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val params = param.args[2] as java.security.AlgorithmParameters
                        val random = param.args[3] as java.security.SecureRandom

                        val paramSpec = try {
                            params.getParameterSpec(IvParameterSpec::class.java)
                        } catch (e: Exception) {
                            try {
                                params.getParameterSpec(GCMParameterSpec::class.java)
                            } catch (e2: Exception) {
                                null
                            }
                        }

                        updateCipherState(cipher, opmode, key, paramSpec, random)
                    } catch (e: Exception) {
                        XposedBridge.log("Error in init(opmode, key, algorithmParams, random): ${e.message}")
                    }
                }
            }
        )
    }

    private fun hookDoFinalMethods(
        cipherClass: Class<*>,
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: Context
    ) {
        // doFinal()
        XposedHelpers.findAndHookMethod(
            cipherClass, "doFinal",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    handleDoFinal(param, context, lpparam.packageName, null)
                }
            }
        )

        // doFinal(byte[] input)
        XposedHelpers.findAndHookMethod(
            cipherClass, "doFinal",
            ByteArray::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val input = param.args[0] as ByteArray
                    handleDoFinal(param, context, lpparam.packageName, input)
                }
            }
        )

        // doFinal(byte[] input, int inputOffset, int inputLen)
        XposedHelpers.findAndHookMethod(
            cipherClass, "doFinal",
            ByteArray::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val input = param.args[0] as ByteArray
                    val offset = param.args[1] as Int
                    val len = param.args[2] as Int
                    val actualInput = input.copyOfRange(offset, offset + len)
                    handleDoFinal(param, context, lpparam.packageName, actualInput)
                }
            }
        )

        // doFinal(byte[] input, int inputOffset, int inputLen, byte[] output)
        XposedHelpers.findAndHookMethod(
            cipherClass, "doFinal",
            ByteArray::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            ByteArray::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val input = param.args[0] as ByteArray
                    val offset = param.args[1] as Int
                    val len = param.args[2] as Int
                    val output = param.args[3] as ByteArray
                    val actualInput = input.copyOfRange(offset, offset + len)
                    handleDoFinalWithOutput(
                        param,
                        context,
                        lpparam.packageName,
                        actualInput,
                        output
                    )
                }
            }
        )

        // doFinal(byte[] input, int inputOffset, int inputLen, byte[] output, int outputOffset)
        XposedHelpers.findAndHookMethod(
            cipherClass, "doFinal",
            ByteArray::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            ByteArray::class.java,
            Int::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val input = param.args[0] as ByteArray
                    val inputOffset = param.args[1] as Int
                    val inputLen = param.args[2] as Int
                    val output = param.args[3] as ByteArray
                    val actualInput = input.copyOfRange(inputOffset, inputOffset + inputLen)
                    handleDoFinalWithOutput(
                        param,
                        context,
                        lpparam.packageName,
                        actualInput,
                        output
                    )
                }
            }
        )
    }

    private fun hookKeyGenerator(lpparam: XC_LoadPackage.LoadPackageParam) {
        try {
            val keyGenClass =
                XposedHelpers.findClass("javax.crypto.KeyGenerator", lpparam.classLoader)

            // generateKey()
            XposedHelpers.findAndHookMethod(
                keyGenClass, "generateKey",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val secretKey = param.result as javax.crypto.SecretKey
                            val keyBytes = secretKey.encoded

                            XposedBridge.log("KeyGenerator.generateKey:")
                            XposedBridge.log("  Algorithm: ${secretKey.algorithm}")
                            XposedBridge.log("  Key: ${keyBytes.toHexString()}")
                            XposedBridge.log("  Key Size: ${keyBytes.size * 8} bits")
                        } catch (e: Exception) {
                            XposedBridge.log("Error in generateKey: ${e.message}")
                        }
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking KeyGenerator: ${e.message}")
        }
    }

    private fun hookKeyPairGenerator(lpparam: XC_LoadPackage.LoadPackageParam) {
        try {
            val keyPairGenClass =
                XposedHelpers.findClass("java.security.KeyPairGenerator", lpparam.classLoader)

            // generateKeyPair() / genKeyPair()
            XposedHelpers.findAndHookMethod(
                keyPairGenClass, "generateKeyPair",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val keyPair = param.result as java.security.KeyPair
                            val publicKey = keyPair.public
                            val privateKey = keyPair.private

                            XposedBridge.log("KeyPairGenerator.generateKeyPair:")
                            XposedBridge.log("  Algorithm: ${publicKey.algorithm}")

                            if (publicKey.algorithm.equals("RSA", ignoreCase = true)) {
                                val keyFactory = java.security.KeyFactory.getInstance("RSA")
                                val pubKeySpec = keyFactory.getKeySpec(
                                    publicKey,
                                    java.security.spec.RSAPublicKeySpec::class.java
                                )

                                XposedBridge.log("  RSA Key Size: ${pubKeySpec.modulus.bitLength()} bits")
                                XposedBridge.log(
                                    "  Modulus: ${
                                        pubKeySpec.modulus.toString(16).take(64)
                                    }..."
                                )
                                XposedBridge.log(
                                    "  Public Exponent: ${
                                        pubKeySpec.publicExponent.toString(
                                            16
                                        )
                                    }"
                                )
                            }
                        } catch (e: Exception) {
                            XposedBridge.log("Error in generateKeyPair: ${e.message}")
                        }
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking KeyPairGenerator: ${e.message}")
        }
    }

    private fun hookKeySpec(lpparam: XC_LoadPackage.LoadPackageParam) {
        try {
            // Hook SecretKeyFactory for key derivation
            val keyFactoryClass =
                XposedHelpers.findClass("javax.crypto.SecretKeyFactory", lpparam.classLoader)

            XposedHelpers.findAndHookMethod(
                keyFactoryClass, "generateSecret",
                java.security.spec.KeySpec::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        try {
                            val keySpec = param.args[0]

                            if (keySpec.javaClass.name.contains("PBEKeySpec")) {
                                val passwordField = keySpec.javaClass.getDeclaredField("password")
                                passwordField.isAccessible = true
                                val password = passwordField.get(keySpec) as CharArray

                                val saltField = keySpec.javaClass.getDeclaredField("salt")
                                saltField.isAccessible = true
                                val salt = saltField.get(keySpec) as? ByteArray

                                val iterationField =
                                    keySpec.javaClass.getDeclaredField("iterationCount")
                                iterationField.isAccessible = true
                                val iterations = iterationField.get(keySpec) as Int

                                val keyLengthField = keySpec.javaClass.getDeclaredField("keyLength")
                                keyLengthField.isAccessible = true
                                val keyLength = keyLengthField.get(keySpec) as Int

                                XposedBridge.log("PBKDF2 Key Derivation:")
                                XposedBridge.log("  Password: ${String(password)}")
                                XposedBridge.log("  Salt: ${salt?.toHexString() ?: "null"}")
                                XposedBridge.log("  Iterations: $iterations")
                                XposedBridge.log("  Key Length: $keyLength bits")
                            }
                        } catch (e: Exception) {
                            XposedBridge.log("Error extracting KeySpec: ${e.message}")
                        }
                    }

                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val secretKey = param.result as javax.crypto.SecretKey
                            val keyBytes = secretKey.encoded

                            XposedBridge.log("  Derived Key: ${keyBytes.toHexString()}")
                        } catch (e: Exception) {
                            XposedBridge.log("Error in generateSecret after: ${e.message}")
                        }
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking KeySpec: ${e.message}")
        }
    }


    private fun handleDoFinal(
        param: XC_MethodHook.MethodHookParam,
        context: Context,
        packageName: String,
        input: ByteArray?
    ) {
        try {
            val cipher = param.thisObject
            val output = param.result as? ByteArray ?: return

            val state = cipherStates[cipher] ?: return

//            XposedBridge.log("handleDoFinal: $output ---- $input")

            sendToProvider(context, packageName, state, input, output)
        } catch (e: Exception) {
            XposedBridge.log("Error in doFinal: ${e.message}")
        }
    }

    private fun handleDoFinalWithOutput(
        param: XC_MethodHook.MethodHookParam,
        context: Context,
        packageName: String,
        input: ByteArray?,
        output: ByteArray
    ) {
        try {
            val cipher = param.thisObject
            val state = cipherStates[cipher] ?: return

            sendToProvider(context, packageName, state, input, output)
        } catch (e: Exception) {
            XposedBridge.log("Error in doFinal with output: ${e.message}")
        }
    }


    private fun updateCipherState(
        cipher: Any,
        opmode: Int,
        key: Key,
        paramSpec: Any?,
        random: java.security.SecureRandom?
    ) {
        val state = cipherStates[cipher] ?: CipherState()

        state.operation = when (opmode) {
            1 -> "ENCRYPT"
            2 -> "DECRYPT"
            3 -> "WRAP"
            4 -> "UNWRAP"
            else -> "UNKNOWN($opmode)"
        }


        state.keyAlgorithm = key.algorithm
        val keyBytes = key.encoded
        if (keyBytes != null) {
            state.key = bytesToHex(keyBytes)
            state.keySize = keyBytes.size * 8
        }

        try {
            val cipherObj = cipher as javax.crypto.Cipher
            state.blockSize = cipherObj.blockSize
        } catch (e: Exception) {

        }

        // Check if RSA
        state.isRSA = key.algorithm.equals("RSA", ignoreCase = true)
        state.isAES = key.algorithm.equals("AES", ignoreCase = true)

        if (state.isRSA) {
            extractRSAKeyInfo(key, state)
        }

        when (paramSpec) {
            is IvParameterSpec -> {
                state.iv = paramSpec.iv.toHexString()
                state.ivSize = paramSpec.iv.size
            }

            is GCMParameterSpec -> {
                state.iv = paramSpec.iv.toHexString()
                state.ivSize = paramSpec.iv.size
                state.gcmTagLength = paramSpec.tLen
            }

            is OAEPParameterSpec -> {
                state.rsaPadding = "OAEP"
                state.oaepHashAlgorithm = paramSpec.digestAlgorithm
                state.oaepMGF = paramSpec.mgfAlgorithm

                try {
                    val mgfParams = paramSpec.mgfParameters
                    if (mgfParams is java.security.spec.MGF1ParameterSpec) {
                        state.oaepMGFHash = mgfParams.digestAlgorithm
                    }
                } catch (e: Exception) {

                }

                // Extract label
                try {
                    val pSource = paramSpec.pSource
                    if (pSource is PSource.PSpecified) {
                        state.oaepLabel = pSource.value.toHexString()
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
        }

        // SecureRandom
        if (random != null) {
            state.secureRandomAlgorithm = random.algorithm
        }

        cipherStates[cipher] = state

    }

    private fun extractRSAKeyInfo(key: Key, state: CipherState) {
        try {
            when (key) {
                is PublicKey -> {
                    val keyFactory = java.security.KeyFactory.getInstance("RSA")
                    val keySpec =
                        keyFactory.getKeySpec(key, java.security.spec.RSAPublicKeySpec::class.java)

                    state.rsaModulus = keySpec.modulus.toString(16)
                    state.rsaPublicExponent = keySpec.publicExponent.toString(16)
                    state.rsaKeySize = keySpec.modulus.bitLength()
                }

                is PrivateKey -> {
                    val keyFactory = java.security.KeyFactory.getInstance("RSA")
                    val keySpec =
                        keyFactory.getKeySpec(key, java.security.spec.RSAPrivateKeySpec::class.java)

                    state.rsaModulus = keySpec.modulus.toString(16)
                    state.rsaPrivateExponent = keySpec.privateExponent.toString(16)
                    state.rsaKeySize = keySpec.modulus.bitLength()
                }
            }
        } catch (e: Exception) {
            XposedBridge.log("Could not extract RSA key info: ${e.message}")
        }
    }


    fun sendToProvider(
        context: Context,
        packageName: String,
        state: CipherState,
        input: ByteArray?,
        output: ByteArray
    ) {

        state.packageName = packageName
        state.input = bytesToHex(input!!)
        state.output = bytesToHex(output!!)
        state.inputHex = bytesToHex(input!!)
        state.outputHex = bytesToHex(output!!)
        val inputAnalysis = input?.let { analyzeBytes(it) }
        val outputAnalysis = analyzeBytes(output)
        state.inputBase64 = inputAnalysis?.base64 ?: ""
        state.inputUtf8 = inputAnalysis?.utf8 ?: ""
        state.inputAscii = inputAnalysis?.ascii ?: ""
        state.inputType = inputAnalysis?.detectedType ?: "none"
        state.outputBase64 = outputAnalysis.base64
        state.outputUtf8 = outputAnalysis.utf8
        state.outputAscii = outputAnalysis.ascii
        state.outputType = outputAnalysis.detectedType
        state.timestamp = System.currentTimeMillis()

        CipherJsonLogger.log(state)

//        val providerInfo = context.packageManager.resolveContentProvider(
//            CompleteCipherProvider.AUTHORITY,
//            0
//        )
//
//        if (providerInfo == null) {
//            XposedBridge.log("ERROR: Provider not found. Is the module app installed?")
//            return
//        }
//
//        XposedBridge.log("Provider found: ${providerInfo.packageName}")
//        try {
//            val values = ContentValues().apply {
//                put("packageName", packageName)
//                put("algorithm", state.algorithm)
//                put("mode", state.mode)
//                put("padding", state.padding)
//                put("operation", state.operation)
//                put("keyAlgorithm", state.keyAlgorithm)
//                put("key", state.key)
//                put("keySize", state.keySize)
//                put("iv", state.iv)
//                put("ivSize", state.ivSize)
//                put("gcmTagLength", state.gcmTagLength)
//                put("provider", state.provider)
//                put("blockSize", state.blockSize)
//                put("isRSA", if (state.isRSA) 1 else 0)
//                put("rsaKeySize", state.rsaKeySize)
//                put("rsaModulus", state.rsaModulus)
//                put("rsaPublicExponent", state.rsaPublicExponent)
//                put("rsaPrivateExponent", state.rsaPrivateExponent)
//                put("rsaPadding", state.rsaPadding)
//                put("oaepHashAlgorithm", state.oaepHashAlgorithm)
//                put("oaepMGF", state.oaepMGF)
//                put("oaepMGFHash", state.oaepMGFHash)
//                put("oaepLabel", state.oaepLabel)
//                put("input", bytesToHex(input!!))
//                put("output", bytesToHex(output!!))
//
//                put("inputHex", bytesToHex(input!!))
//                put("outputHex", bytesToHex(output!!))
//
//                val inputAnalysis = input?.let { analyzeBytes(it) }
//                val outputAnalysis = analyzeBytes(output)
//                put("inputBase64", inputAnalysis?.base64 ?: "")
//                put("inputUtf8", inputAnalysis?.utf8 ?: "")
//                put("inputAscii", inputAnalysis?.ascii ?: "")
//                put("inputType", inputAnalysis?.detectedType ?: "none")
//                put("inputIsPrintable", inputAnalysis?.isPrintable ?: false)
//                put("inputEntropy", inputAnalysis?.entropy ?: 0.0)
//                put("outputBase64", outputAnalysis.base64)
//                put("outputUtf8", outputAnalysis.utf8)
//                put("outputAscii", outputAnalysis.ascii)
//                put("outputType", outputAnalysis.detectedType)
//                put("outputIsPrintable", outputAnalysis.isPrintable)
//                put("outputEntropy", outputAnalysis.entropy)
//                put("timestamp", System.currentTimeMillis())
//
//            }
//
//            context.contentResolver.insert(CompleteCipherProvider.CONTENT_URI, values)
//        } catch (e: Exception) {
//            XposedBridge.log("Error sending to provider: ${e.message}")
//        }
    }
}


data class CipherState(
    var id: Long = 0,
    var packageName: String = "",

    // Algorithm details
    var algorithm: String = "",              // "AES/CBC/PKCS5Padding"
    var mode: String = "",                   // "CBC", "GCM", "ECB"
    var padding: String = "",                // "PKCS5Padding", "NoPadding"
    var operation: String = "",              // "ENCRYPT", "DECRYPT"
    val provider: String = "",               // "BC", "SunJCE"

    // Key information
    var keyAlgorithm: String = "",           // "AES", "RSA"
    var key: String = "",                    // Hex string
    var keySize: Int = 0,                   // 128, 192, 256 bits

    // IV information
    var iv: String = "",                     // Hex string
    var ivSize: Int = 0,                    // Bytes
    var gcmTagLength: Int = 0,              // For GCM mode

    // Block cipher info
    var blockSize: Int = 0,                 // Bytes

    // RSA specific
    var isRSA: Boolean = false,
    var rsaKeySize: Int = 0,                // 1024, 2048, 4096
    var rsaModulus: String = "",             // Hex string
    var rsaPublicExponent: String = "",      // Usually "10001" (65537)
    var rsaPrivateExponent: String = "",     // Hex string (if available)
    var rsaPadding: String = "",             // "OAEP", "PKCS1Padding"
    var oaepHashAlgorithm: String = "",      // "SHA-256"
    var oaepMGF: String = "",                // "MGF1"
    var oaepMGFHash: String = "",            // "SHA-256"
    var oaepLabel: String = "",              // Hex string

    // Random
    var secureRandomAlgorithm: String = "",

    // Input/Output data
    var input: String = "",                  // Hex string
    var output: String = "",                 // Hex string
    var inputSize: Int = 0,                 // Bytes
    var outputSize: Int = 0,                // Bytes
    var inputHex: String = "",
    var outputHex: String = "",
    var inputAnalysis: String = "",
    var outputAnalysis: String = "",
    var inputBase64: String = "",
    var inputUtf8: String = "",
    var inputAscii: String = "",
    var inputType: String = "",
    var inputIsPrintable: String = "",
    var inputEntropy: String = "",

    var outputBase64: String = "",
    var outputUtf8: String = "",
    var outputAscii: String = "",
    var outputType: String = "",
    var outputIsPrintable: String = "",
    var outputEntropy: String = "",

    var timestamp: Long = 0,
    var isAES: Boolean = false,
    var isBase64: Boolean = false,
    var isMessageDigest: Boolean = false,
    var isKeyStore: Boolean = false
)
