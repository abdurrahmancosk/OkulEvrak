package com.okulevrak.app

import com.okulevrak.app.data.plan.PlanKatalogu
import java.io.File

/** Testlerde uygulamaya gömülü plan dosyalarını doğrudan kaynak klasöründen okur. */
val testKatalogu = PlanKatalogu { File("src/main/assets/$it").inputStream() }
