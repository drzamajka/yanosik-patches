package app.polishapps.patches.yanosik.androidauto

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableField.Companion.toMutable
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import app.polishapps.patches.shared.Constants.COMPATIBILITY_YANOSIK_CLUSTER
import app.polishapps.patches.shared.Constants.YANOSIK_26_11_0
import app.polishapps.patches.shared.Constants.YANOSIK_26_11_1
import app.polishapps.patches.shared.methodFingerprint
import app.polishapps.patches.shared.targetsFor
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.ImmutableField
import org.w3c.dom.Element

private const val SERVICE = "pl.neptis.features.androidauto.nav.AutoService"
private const val CLUSTER = "androidx.car.app.category.FEATURE_CLUSTER"
private const val BINDER = "Landroidx/car/app/CarAppBinder;"
private const val INFO = "Landroidx/car/app/SessionInfo;"
private const val CONTEXT = "Landroidx/car/app/i;"
private const val FLAG = "$CONTEXT->morpheCluster:Z"
private const val NAVIGATION = "Landroidx/car/app/navigation/b;"
private const val TEMPLATE = "Landroidx/car/app/navigation/model/NavigationTemplate;"
private const val STRIP = "Landroidx/car/app/model/ActionStrip;"
private const val ACTION = "Landroidx/car/app/model/Action;"
private const val ROUTING = "Landroidx/car/app/navigation/model/RoutingInfo;"
private const val ESTIMATE = "Landroidx/car/app/navigation/model/TravelEstimate;"

private fun Element.named(tag: String, name: String): List<Element> {
    val nodes = getElementsByTagName(tag)
    return (0 until nodes.length).map { nodes.item(it) as Element }
        .filter { it.getAttribute("android:name") == name }
}

private val clusterManifestPatch = resourcePatch {
    compatibleWith(COMPATIBILITY_YANOSIK_CLUSTER)

    execute {
        document("AndroidManifest.xml").use { manifest ->
            val service = manifest.documentElement.named("service", SERVICE).singleOrNull()
                ?: throw PatchException("Expected one Yanosik AutoService")
            val filter = service.named("action", "androidx.car.app.CarAppService")
                .map { it.parentNode as Element }
                .singleOrNull { it.named("category", "androidx.car.app.category.NAVIGATION").isNotEmpty() }
                ?: throw PatchException("AutoService navigation intent filter not found")
            if (filter.named("category", CLUSTER).isEmpty()) {
                filter.appendChild(manifest.createElement("category").apply { setAttribute("android:name", CLUSTER) })
            }
        }
    }
}

private data class ClusterTargets(
    val session: String,
    val mapSession: String,
    val mapController: String,
    val observer: String,
    val owner: String,
    val screen: String,
    val mapScreen: String,
    val screenManager: String,
    val effects: String,
    val dispatcher: String,
    val lazy: String,
    val login: String,
    val nightEvent: String,
    val template: String,
    val templateBuilder: String,
    val stripBuilder: String,
    val stateFlow: String,
    val navigating: String,
    val navigationInfo: String,
)

private val targetsByVersion = mapOf(
    YANOSIK_26_11_0 to ClusterTargets(
        session = "Lncj;",
        mapSession = "Lg9c;",
        mapController = "Lc6c;",
        observer = "Lf9c;",
        owner = "Lkfb;",
        screen = "Ltsi;",
        mapScreen = "Loed;",
        screenManager = "Leti;",
        effects = "Lbed;",
        dispatcher = "Ljb6;->a:Ljw5;",
        lazy = "Lsyk;",
        login = "Llom;",
        nightEvent = "Larc;",
        template = "Lc6l;",
        templateBuilder = "Lhgd;",
        stripBuilder = "Lee;",
        stateFlow = "Lu6h;",
        navigating = "Lpd0;",
        navigationInfo = "Ligd;",
    ),
    YANOSIK_26_11_1 to ClusterTargets(
        session = "Lkdj;",
        mapSession = "Leac;",
        mapController = "La7c;",
        observer = "Ldac;",
        owner = "Ljgb;",
        screen = "Lqti;",
        mapScreen = "Llfd;",
        screenManager = "Laui;",
        effects = "Lyed;",
        dispatcher = "Lkc6;->a:Lmx5;",
        lazy = "Lpzk;",
        login = "Lipm;",
        nightEvent = "Lxrc;",
        template = "Lz6l;",
        templateBuilder = "Lehd;",
        stripBuilder = "Lfe;",
        stateFlow = "Lp7h;",
        navigating = "Lqd0;",
        navigationInfo = "Lfhd;",
    ),
)

// R8 inlined Session.onCreateScreen and the navigation collectors. Require a unique anchor
// and check the registers used by each insertion on both pinned builds.
private fun MutableMethod.anchor(opcode: Opcode, reference: String, a: Int? = null, b: Int? = null): Int {
    val code = instructions.toList()
    return code.indices.singleOrNull { index ->
        val instruction = code[index]
        instruction.opcode == opcode &&
            (instruction as? ReferenceInstruction)?.reference.toString().startsWith(reference) &&
            (a == null || (instruction as? OneRegisterInstruction)?.registerA == a) &&
            (b == null || (instruction as? TwoRegisterInstruction)?.registerB == b)
    } ?: throw PatchException("Unexpected $reference in $definingClass->$name")
}

private fun MutableMethod.insert(index: Int, code: String, vararg labels: ExternalLabel) {
    addInstructionsWithLabels(index, code, ExternalLabel("main", getInstruction(index)), *labels)
}

private fun BytecodePatchContext.patchBinder(t: ClusterTargets) {
    // Every binder owns its SessionInfo. Store the type on the corresponding CarContext
    // before ON_CREATE. The host can attach, remove or recreate either display first.
    val context = mutableClassDefBy(CONTEXT)
    val flag = ImmutableField(CONTEXT, "morpheCluster", "Z", AccessFlags.PUBLIC.value, null, emptyList(), emptySet())
    context.fields.add(flag.toMutable())

    methodFingerprint(
        BINDER, "lambda\$onAppCreate\$0",
        listOf("Landroidx/car/app/ICarHost;", "Landroid/content/res/Configuration;", "Landroid/content/Intent;"),
        "Ljava/lang/Object;",
    ).method.apply {
        val store = anchor(Opcode.IPUT_OBJECT, "${t.mapSession}->f0:${t.mapScreen}", 11, 3)
        val screen = anchor(Opcode.NEW_INSTANCE, t.mapScreen, 11)
        val night = anchor(Opcode.NEW_INSTANCE, t.nightEvent, 2)
        val api = anchor(Opcode.IPUT, "$CONTEXT->d:I", 4, 5)

        // The constructor wires the shared navigation and location sources to this screen's
        // own MapController. Leaving MapSession.screen unset keeps the Compose overlay off.
        // Do not launch the main screen's GPS switcher, permission UI or navigation intent.
        insert(
            store,
            """
                iget-boolean v2, v12, $FLAG
                if-eqz v2, :main
                invoke-virtual {v0, v11}, ${t.screenManager}->e(${t.screen})V
                const/4 v2, 0x0
                return-object v2
            """,
        )
        // Only the main display publishes the global day/night event.
        insert(
            night,
            """
                iget-boolean v2, v12, $FLAG
                if-eqz v2, :main
                goto/16 :screen
            """,
            ExternalLabel("screen", getInstruction(screen)),
        )
        insert(
            api + 1,
            """
                invoke-virtual {v0}, $BINDER->getCurrentSessionInfo()$INFO
                move-result-object v4
                invoke-virtual {v4}, $INFO->getDisplayType()I
                move-result v4
                const/4 v6, 0x1
                if-ne v4, v6, :main
                iput-boolean v6, v5, $FLAG
            """,
        )
    }

    methodFingerprint(BINDER, "onNewIntentInternal", listOf(t.session, "Landroid/content/Intent;"), "V")
        .method.insert(
            0,
            """
                iget-object v0, p1, ${t.session}->g:$CONTEXT
                iget-boolean v0, v0, $FLAG
                if-eqz v0, :main
                return-void
            """,
        )
    methodFingerprint(BINDER, "onConfigurationChangedInternal", listOf(t.session, "Landroid/content/res/Configuration;"), "V")
        .method.apply {
            // Keep the per-display configuration and style flow, skip the global event.
            val night = anchor(Opcode.NEW_INSTANCE, t.nightEvent)
            insert(
                night,
                """
                    iget-boolean v0, p1, $FLAG
                    if-eqz v0, :main
                    return-void
                """,
            )
        }
}

private fun BytecodePatchContext.patchLifecycle(t: ClusterTargets) {
    // AutoService's additional observer rotates service state and handles phone events.
    // These are process-wide responsibilities of the main session.
    for (event in listOf("onCreate", "onResume", "onDestroy")) {
        methodFingerprint("Lgf1;", event, listOf(t.owner), "V").method.insert(
            0,
            """
                iget-object v0, p0, Lgf1;->d:${t.mapSession}
                iget-object v0, v0, ${t.session}->g:$CONTEXT
                iget-boolean v0, v0, $FLAG
                if-eqz v0, :main
                return-void
            """,
        )
    }

    methodFingerprint(t.observer, "onCreate", listOf(t.owner), "V").method.apply {
        // Keep the original ComposableSurfaceCallback. Each MapSession has its own lazy
        // callback, VirtualDisplay, Presentation and ComposeView. SurfaceContainer supplies
        // width, height and DPI every time the host replaces that display's surface.
        val manager = anchor(Opcode.IGET_OBJECT, "${t.mapSession}->i0:$NAVIGATION", 4, 0)
        val style = anchor(Opcode.IGET_OBJECT, "${t.mapSession}->F:", 4, 0)
        val layers = anchor(Opcode.IGET_OBJECT, "${t.mapController}->b:", 2, 1)
        if (!(manager < style && style < layers)) throw PatchException("Unexpected MapSession lifecycle")

        // Stop after style, cursor and layer bindings, before POI and sign-in overlays.
        insert(
            layers,
            """
                iget-object v2, v0, ${t.session}->g:$CONTEXT
                iget-boolean v2, v2, $FLAG
                if-eqz v2, :main
                return-void
            """,
        )
        // Restore the three constants normally set by the traffic-alert subscription.
        insert(
            manager,
            """
                iget-boolean v4, v3, $FLAG
                if-eqz v4, :main
                const/4 v7, 0x3
                const/4 v9, 0x2
                const/4 v10, 0x0
                goto/16 :style
            """,
            ExternalLabel("style", getInstruction(style)),
        )
    }

    methodFingerprint(t.observer, "onDestroy", listOf(t.owner), "V").method.apply {
        val traffic = anchor(Opcode.IGET_OBJECT, "${t.mapSession}->c0:", 6, 5)
        val detach = anchor(Opcode.IGET_OBJECT, "${t.session}->g:$CONTEXT", 6, 5)
        // The cluster never subscribed to traffic alerts. Dispose its own presentation
        // even if onSurfaceDestroyed was missed, then unregister the surface callback.
        insert(
            traffic,
            """
                iget-object v0, p0, ${t.session}->g:$CONTEXT
                iget-boolean v0, v0, $FLAG
                if-eqz v0, :main
                iget-object v0, p0, ${t.mapSession}->e0:${t.lazy}
                invoke-virtual {v0}, ${t.lazy}->getValue()Ljava/lang/Object;
                move-result-object v0
                check-cast v0, Llo3;
                invoke-virtual {v0}, Llo3;->a()V
                const/4 v0, 0x0
                goto/16 :detach
            """,
            ExternalLabel("detach", getInstruction(detach)),
        )
    }
}

private fun BytecodePatchContext.patchMapScreen(t: ClusterTargets) {
    // Cluster hosts accept only NavigationTemplate. Supply the required action strip
    // with an inert app icon. R8 removed the builder constructor, so use the same
    // Object.<init> call as NavigationScreen's template factory in both builds.
    methodFingerprint(t.mapScreen, "n", returnType = t.template).method.insert(
        0,
        """
            invoke-virtual {p0}, ${t.screen}->f()$CONTEXT
            move-result-object v0
            iget-boolean v0, v0, $FLAG
            if-eqz v0, :main
            new-instance v0, ${t.stripBuilder}
            invoke-direct {v0}, ${t.stripBuilder}-><init>()V
            sget-object v1, $ACTION->APP_ICON:$ACTION
            invoke-virtual {v0, v1}, ${t.stripBuilder}->a($ACTION)V
            invoke-virtual {v0}, ${t.stripBuilder}->b()$STRIP
            move-result-object v0
            new-instance v1, ${t.templateBuilder}
            invoke-direct {v1}, Ljava/lang/Object;-><init>()V
            iput-object v0, v1, ${t.templateBuilder}->d:$STRIP
            iget-object v0, p0, ${t.mapScreen}->o0:${t.stateFlow}
            invoke-virtual {v0}, ${t.stateFlow}->getValue()Ljava/lang/Object;
            move-result-object v0
            instance-of v2, v0, ${t.navigating}
            if-eqz v2, :build
            check-cast v0, ${t.navigating}
            iget-object v2, v0, ${t.navigating}->f:$ESTIMATE
            iput-object v2, v1, ${t.templateBuilder}->c:$ESTIMATE
            iget-object v2, v0, ${t.navigating}->c:$ROUTING
            if-eqz v2, :fallback
            iget-object v3, v0, ${t.navigating}->e:Landroidx/car/app/model/CarColor;
            if-nez v3, :guidance
            :fallback
            iget-object v2, v0, ${t.navigating}->d:$ROUTING
            :guidance
            iput-object v2, v1, ${t.templateBuilder}->a:${t.navigationInfo}
            :build
            new-instance v0, $TEMPLATE
            invoke-direct {v0, v1}, $TEMPLATE-><init>(${t.templateBuilder})V
            return-object v0
        """,
    )

    // Screen.repeatOnLifecycle(RESUMED) normally starts input, trip reporting, alerts
    // and finally NavigationMapEffectsProvider. Keep template invalidation and map
    // effects. FREE_RIDE tracks the location provider, NAVIGATION follows the shared
    // route and snapped position. Both coroutines are cancelled with this screen.
    methodFingerprint(t.effects, "invokeSuspend", listOf("Ljava/lang/Object;"), "Ljava/lang/Object;").method.apply {
        val start = anchor(Opcode.IGET_OBJECT, "${t.mapScreen}->m0:", 0, 10)
        val updates = anchor(Opcode.NEW_INSTANCE, t.effects, 0)
        val ui = anchor(Opcode.IGET_OBJECT, "${t.mapScreen}->F:", 0, 10)
        val onState = anchor(Opcode.IGET_OBJECT, "${t.mapScreen}->B:", 1, 2)
        val effects = anchor(Opcode.IGET_OBJECT, "${t.mapScreen}->l0:Lyp0;", 4, 10)
        val dispatch = anchor(Opcode.SGET_OBJECT, t.dispatcher)
        val map = effects - 5
        if (!(start < updates && updates < ui && ui < dispatch && dispatch < map && effects < onState) ||
            getInstruction(map).opcode != Opcode.NEW_INSTANCE ||
            getInstruction(map + 2).opcode != Opcode.INVOKE_DIRECT
        ) throw PatchException("Unexpected map effect collector in $definingClass")

        // A state change refreshes only this display's NavigationTemplate. Do not
        // construct interactive main-screen templates or acknowledge alerts here.
        insert(
            onState,
            """
                iget-boolean v1, v5, $FLAG
                if-eqz v1, :main
                invoke-virtual {v2}, ${t.screen}->l()V
                return-object v3
            """,
        )
        insert(
            ui,
            """
                iget-boolean v0, v5, $FLAG
                if-eqz v0, :main
                sget-object v0, ${t.dispatcher}
                const/4 v8, 0x0
                goto/16 :map
            """,
            ExternalLabel("map", getInstruction(map)),
        )
        // v1 is the scope, v2 the screen flow, v3 Unit, v4 null, v5 CarContext,
        // v10 NavigationScreen. Preserve the app's location and account gates.
        // ART merges both paths at :updates. The main UI later reads v12 and p0
        // as integers even though the cluster skips that UI at the second guard.
        insert(
            start,
            """
                iget-boolean v6, v5, $FLAG
                if-eqz v6, :main
                const-string v6, "android.permission.ACCESS_FINE_LOCATION"
                invoke-virtual {v5, v6}, Landroid/content/Context;->checkSelfPermission(Ljava/lang/String;)I
                move-result v6
                if-nez v6, :idle
                invoke-static {}, ${t.login}->d()Z
                move-result v6
                if-eqz v6, :idle
                const/4 v12, 0x2
                const/16 p0, 0x4
                const/16 v17, 0x1
                const/4 v9, 0x3
                goto/16 :updates
                :idle
                return-object v3
            """,
            ExternalLabel("updates", getInstruction(updates)),
        )
    }

    // The map effects also emit Trip updates. Only the main NavigationManager owns
    // navigationStarted / updateTrip / navigationEnded and the existing maneuver feed.
    methodFingerprint(NAVIGATION, "b", listOf("Landroidx/car/app/navigation/model/Trip;"), "V").method.insert(
        0,
        """
            iget-object v0, p0, $NAVIGATION->a:$CONTEXT
            iget-boolean v0, v0, $FLAG
            if-eqz v0, :main
            return-void
        """,
    )
}

@Suppress("unused")
val enableClusterMapPatch = bytecodePatch(
    name = "Enable Android Auto cluster map",
    description = "Shows a live map while driving and adds route guidance during navigation when Android Auto " +
        "provides a cluster display (Car App API 6 or later).",
    default = false,
) {
    compatibleWith(COMPATIBILITY_YANOSIK_CLUSTER)
    dependsOn(clusterManifestPatch)

    execute {
        val targets = targetsFor(targetsByVersion)
        patchBinder(targets)
        patchLifecycle(targets)
        patchMapScreen(targets)
    }
}
