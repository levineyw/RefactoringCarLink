import com.android.build.gradle.internal.api.BaseVariantOutputImpl
import java.text.SimpleDateFormat
import java.util.Date

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
    id("com.google.devtools.ksp") version "1.8.21-1.0.11"
}

android {
    namespace = "com.bicv.carlink"
    compileSdk = 33

    // 将构建输出目录设置为与 app-carlink 同级
    buildDir = File("../build")

    defaultConfig {
        applicationId = "com.bicv.carlink"
        minSdk = 30
        targetSdk = 33
        versionCode = 1
        versionName = SimpleDateFormat("yyyyMMddHH").format(Date())
        multiDexEnabled = true
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // roomigrant
        javaCompileOptions {
            annotationProcessorOptions {
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }
        ndk {
            //noinspection ChromeOsAbiSupport 此项目仅在arm64-v8a平台
            abiFilters += listOf("arm64-v8a")
        }
    }

//    flavorDimensions += "device"

//    productFlavors {
//        create("f310s") {
//            dimension = "device"
//        }
//        create("f520m") {
//            dimension = "device"
//        }
//        create("f520s") {
//            dimension = "device"
//        }
//    }

    signingConfigs {
        create("release") {
            storeFile = file("..\\keystore\\platform_0903.jks")
            storePassword = "android"
            keyAlias = "android"
            keyPassword = "android"
            /*storeFile = file("..\\keystore\\SGMWSignature.keystore")
            storePassword = "SGMW.5050"
            keyAlias = "SGMWKeystore"
            keyPassword = "SGMW.5050"*/
        }

        getByName("debug") {
            storeFile = file("..\\keystore\\platform_0903.jks")
            storePassword = "android"
            keyAlias = "android"
            keyPassword = "android"
            /*storeFile = file("..\\keystore\\SGMWSignature.keystore")
            storePassword = "SGMW.5050"
            keyAlias = "SGMWKeystore"
            keyPassword = "SGMW.5050"*/
        }
    }

    buildFeatures {
        viewBinding = true
        dataBinding = true
        buildConfig = true
        aidl = true
    }

    buildTypes {
        getByName("release") {
            isDebuggable = false
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android.txt"), "proguard-rules.pro")
            versionNameSuffix = "-release"
            signingConfig = signingConfigs.getByName("release")
        }
        getByName("debug") {
            isDebuggable = true
            isProfileable = true
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android.txt"), "proguard-rules.pro")
            versionNameSuffix = "-debug"
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    applicationVariants.all {
        outputs.all {
            (this as BaseVariantOutputImpl).outputFileName = "BicvCarlink.apk"
        }
    }

    sourceSets {
        named("main") {
            jniLibs.srcDirs("libs")
            java.srcDirs(listOf("src/main/java-a29-y3", "src/main/java"))
            res.srcDirs(listOf("src/main/res-a29-y3", "src/main/res"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }

//    afterEvaluate {
//        android.applicationVariants.all {
//            val variantName = name
//            val flavorName = variantName.substringBefore("Debug", variantName).substringBefore("Release", variantName)
//
//            val jarFile = when (flavorName.lowercase()) {
//                "f310s" -> "flavors/f310s/libs/classes-f310s.jar"
//                "f520m" -> "flavors/f520m/libs/classes-f520m.jar"
//                "f520s" -> "flavors/f520s/libs/classes-f520s.jar"
//                else -> null
//            }
//
//            jarFile?.let {
//                dependencies.add("compileOnly", files(it))
//            }
//        }
//    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.?ar"), "exclude" to listOf("framework-33-bt.jar", "framework-33.jar", "android.car-20251209.jar", "android.hardware.automotive.vehicle-V2.0-java-1016.jar"))))
    implementation("androidx.activity:activity:1.7.0")
    compileOnly(files("libs/android.hardware.automotive.vehicle-V2.0-java-1016.jar"))
    compileOnly(files("libs/framework-33-bt.jar"))
    compileOnly(files("libs/framework-33.jar"))
    compileOnly(files("libs/android.car-20251209.jar"))
    ///////////////////
    implementation("androidx.core:core-ktx:1.8.0")
    implementation("androidx.appcompat:appcompat:1.5.0")
    implementation("com.google.android.material:material:1.8.0")
    implementation("com.google.code.findbugs:findbugs-annotations:3.0.1")
    implementation("io.grpc:grpc-protobuf-lite:1.57.0")
    implementation("com.google.crypto.tink:tink-android:1.6.0")
    // room
    implementation("androidx.room:room-runtime:2.5.0")
    implementation("androidx.room:room-ktx:2.5.0")
    ksp("androidx.room:room-compiler:2.5.0")
    implementation("com.github.MatrixDev.Roomigrant:RoomigrantLib:0.3.4")
    kapt("com.github.MatrixDev.Roomigrant:RoomigrantCompiler:0.3.4")
    // dialog
    implementation("com.github.li-xiaojun:XPopup:2.10.0")
    implementation("com.github.li-xiaojun:XPopupExt:1.0.1")
    // coil
//    implementation("io.coil-kt:coil:2.6.0")
    // 功能扩展控件
//    implementation("com.github.RuffianZhong:RWidgetHelper:androidx.v0.0.14")
    // mmkv
    implementation("com.tencent:mmkv:1.3.1")
    // multidex
    implementation("androidx.multidex:multidex:2.0.1")
    // App-start up
    implementation("androidx.startup:startup-runtime:1.1.0")
    implementation("androidx.recyclerview:recyclerview:1.2.0")
    implementation("androidx.activity:activity-ktx:1.7.0")
    implementation("androidx.constraintlayout:constraintlayout:2.0.4")
    implementation("androidx.viewpager2:viewpager2:1.0.0")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("androidx.localbroadcastmanager:localbroadcastmanager:1.1.0")
    implementation("androidx.legacy:legacy-support-v4:1.0.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.0.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.0.0")
    implementation("androidx.fragment:fragment-ktx:1.3.6")
    // LiveEventBus
    implementation("io.github.jeremyliao:live-event-bus-x:1.8.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.3")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.4.0")

    implementation("com.linkedin.dexmaker:dexmaker:2.28.3")

    implementation("com.google.guava:guava:32.1.3-android")
    api(project(":library-aidl"))

    // SplashScreen向下兼容
    implementation("androidx.core:core-splashscreen:1.0.1")

    // RxJava 3.x 核心库
    implementation("io.reactivex.rxjava3:rxjava:3.1.5")
    // RxAndroid 主线程调度器
    implementation("io.reactivex.rxjava3:rxandroid:3.0.2")
}