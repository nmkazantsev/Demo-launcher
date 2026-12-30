package com.nikitos;

import com.nikitos.main.camera.Camera;
import com.nikitos.main.debugger.Axes;
import com.nikitos.main.debugger.DebugValueFloat;
import com.nikitos.main.debugger.Debugger;
import com.nikitos.main.frameBuffers.FrameBuffer;
import com.nikitos.main.images.PFont;
import com.nikitos.main.images.PImage;
import com.nikitos.main.keyboard.KeyListener;
import com.nikitos.main.keyboard.KeyboardProcessor;
import com.nikitos.main.light.AmbientLight;
import com.nikitos.main.light.DirectedLight;
import com.nikitos.main.light.Material;
import com.nikitos.main.shaders.Shader;
import com.nikitos.main.shaders.default_adaptors.LightShaderAdaptor;
import com.nikitos.main.shaders.default_adaptors.MainShaderAdaptor;
import com.nikitos.main.shaders.default_adaptors.SkyBoxShaderAdaptor;
import com.nikitos.main.touch.TouchProcessor;
import com.nikitos.main.vertices.Polygon;
import com.nikitos.main.vertices.Shape;
import com.nikitos.main.vertices.SimplePolygon;
import com.nikitos.main.vertices.SkyBox;
import com.nikitos.maths.Matrix;
import com.nikitos.maths.PVector;
import com.nikitos.maths.Vec3;
import com.nikitos.platformBridge.*;
import com.nikitos.utils.FileUtils;
import com.nikitos.utils.Utils;

import java.util.List;
import java.util.function.Function;

public class MainRenderer extends GamePageClass {
    private final ErrorPrinter errorPrinter;
    private final Engine engine;
    private final Shader shader, lightShader;
    private final PlatformBridge pb;

    private float[] matrix = new float[16];

    private Camera camera;

    private final SimplePolygon simplePolygon, one, two;
    private final Polygon keyboardPolygon;
    private final Shape shape;

    private final SkyBox skyBox;
    private final Shader skyBoxShader;

    private FrameBuffer fb;

    // private final SourceLight sourceLight;
    private final AmbientLight ambientLight;
    private final DirectedLight directedLight1;
    private final Material material;

    private DebugValueFloat camPos = Debugger.addDebugValueFloat(1, 5, "cam poz z");

    private final TouchProcessor onetp, twotp;
    private Vec3 one_pos = null, two_pos = null;

    AudioPlayer audioPlayer;

    private final GeneralPlatformBridge gl;
    private final GLConstBridge glc;

    private Axes axes;
    private final PVector keyboardPolygonPosition = new PVector(260, 260, 2);
    private final float keyboardPolygonSize = 140f;
    private final float keyboardPolygonSpeed = 8f;
    private float rotationDegrees;
    private float animationMillis;
    private boolean simplePolygonVisible;


    public MainRenderer() {

        KeyListener keyListener = new KeyListener("V", new Function<String, Void>() {
            @Override
            public Void apply(String s) {
                throw new RuntimeException("test exception");
                //return null;
            }
        }, this);

        gl = CoreRenderer.engine.getPlatformBridge().getGeneralPlatformBridge();
        glc = CoreRenderer.engine.getPlatformBridge().getGLConstBridge();
        simplePolygon = new SimplePolygon(this::redraw_polig, true, 0, this);
        System.out.println("Java home: " + System.getProperty("java.home"));
        String version = System.getProperty("java.version");
        camPos.value = 3;
        engine = CoreRenderer.engine;
        engine.getPlatformBridge().log_i("Main renderer", "Main renderer is running at java " + version);
        errorPrinter = engine.getPlatformBridge().getErrorPrinter();

        pb = engine.getPlatformBridge();
        pb.log_i("main_renderer", "created main renderer");
        FileUtils fileUtils = new FileUtils();
        shader = new Shader(
                "vertex_shader.glsl",
                "fragment_shader.glsl",
                this, new MainShaderAdaptor());

        matrix = Matrix.resetTranslateMatrix(matrix);

        // simplePolygon = new SimplePolygon(this::redraw, true, 0, this);
        one = new SimplePolygon(this::redraw, true, 0, this);
        two = new SimplePolygon(this::redraw, true, 0, this);
        keyboardPolygon = new Polygon(this::redrawKeyboardPolygon, true, 0, this);

       /* shape = new Shape("ponchik/ponchik.obj", "ponchik/albedo.png", this);
        shape.addNormalMap("ponchik/normal.png");
*/
         shape = new Shape("Body.obj", "Tank_BaseColor.png", this);
        shape.addNormalMap("Tank_Normal.png");

        skyBox = new SkyBox("skybox/", "jpg", this);

        skyBoxShader = new Shader(
                "skybox/skybox_vertex.glsl",
                "skybox/skybox_fragment.glsl",
                this, new SkyBoxShaderAdaptor());

        lightShader = new Shader(
                "shape/vertex_shader_light.glsl",
                "shape/fragment_shader_light.glsl",
                this, new LightShaderAdaptor());

        ambientLight = new AmbientLight(this);
        ambientLight.color = new PVector(0.3f, 0.3f, 0.3f);

        directedLight1 = new DirectedLight(this);
        directedLight1.direction = PVector.normalize(new PVector(-1, 0, -1));
        directedLight1.color = new PVector(1f);
        directedLight1.diffuse = 0.6f;
        directedLight1.specular = 1.8f;

       /* directedLight2 = new DirectedLight(this);
        directedLight2.direction = new Vec3(0, 1, 0);
        directedLight2.color = new Vec3(0.6f);
        directedLight2.diffuse = 0.9f;
        directedLight2.specular = 0.8f;

        */
        /*sourceLight = new SourceLight(this);
        sourceLight.diffuse = 0.8f;
        sourceLight.specular = 0.9f;
        sourceLight.constant = 1f;
        sourceLight.linear = 0.01f;
        sourceLight.quadratic = 0.01f;
        sourceLight.color = new PVector(0.5f);
        sourceLight.position = new PVector(0f, 0, 4);
        sourceLight.direction = new PVector(-0.3f, 0, -1);
        sourceLight.outerCutOff = cos(radians(40));
        sourceLight.cutOff = cos(radians(30f));*/

        material = new Material(this);
        material.ambient = new PVector(0.08f);
        material.diffuse = new PVector(0.6f);
        material.specular = new PVector(0.15f);
        material.shininess = 16f;

        onetp = new TouchProcessor(
                TouchPoint -> (TouchPoint.touchX < 500 * Utils.getKx() && TouchPoint.touchY < 500 * Utils.getKy()),
                null, TouchPoint -> {
            one_pos = new Vec3(TouchPoint.touchX, TouchPoint.touchY);
            return null;
        }, TouchPoint -> {
            one_pos = null;
            //CoreRenderer.engine.startNewPage(new GameResultRenderer("win"));
            return null;
        }, null
        );

        twotp = new TouchProcessor(
                TouchPoint -> (TouchPoint.touchX > Utils.getX() - 500 * Utils.getKx() && TouchPoint.touchY > Utils.getY() - 500 * Utils.getKy()),
                null, TouchPoint -> {
            two_pos = new Vec3(TouchPoint.touchX, TouchPoint.touchY);
            return null;
        }, TouchPoint -> {
            two_pos = null;
            return null;
        }, null
        );
        new TouchProcessor(
                TouchPoint -> true,
                null
                , TouchPoint -> {
            System.out.println("touch");
            return null;
        }, null,
                this).setPriority(-1);

        axes = new Axes(this);
        audioPlayer = CoreRenderer.engine.getPlatformBridge().getAudioPlayer();
        audioPlayer.playMusic("test.mp3", false);

        Debugger.debuggerInit();
        for (int i = 0; i < 13; i++) {
            Debugger.addDebugValueFloat(0, 10, String.valueOf(i));
        }

    }

    @Override
    public void onSurfaceChanged(int x, int y) {
        fb = new FrameBuffer(x, y, this);
        camera = new Camera(x, Utils.getY());
        camera.resetFor2d();
    }

    @Override
    public void update(float dtMillis) {
        rotationDegrees += dtMillis / 50.0f;
        animationMillis += dtMillis;
        simplePolygonVisible = animationMillis % 1000.0f > 500.0f;
        updateKeyboardPolygon(dtMillis);
    }

    @Override
    public void render() {

        Utils.background(0, 0, 0);
        errorPrinter.checkGLErrors("on draw");
        // errorPrinter.printOpenGLState();
        fb.apply();
        skyBoxShader.apply();
        //shader.apply();
        camera.resetFor3d();
        camera.cameraSettings.eyeZ = camPos.value;
        camera.apply();

        skyBox.prepareAndDraw();

        lightShader.apply();
        material.apply();
        camera.apply();
        matrix = Matrix.resetTranslateMatrix(matrix);
        //gl.glDisable(glc.GL_CULL_FACE());
        Matrix.applyMatrix(matrix);
        Matrix.scaleM(matrix, 0, 0.2f, 0.2f, 0.2f);
        Matrix.rotateM(matrix, 0, rotationDegrees, 0, 1, 1);
        Matrix.applyMatrix(matrix);
        shape.prepareAndDraw();
        fb.connectDefaultFrameBuffer();
        shader.apply();
        engine.glClear();
        camera.resetFor2d();
        camera.apply();
        matrix = Matrix.resetTranslateMatrix(matrix);
        Matrix.applyMatrix(matrix);
        //for (int i = 0; i < 1000; i++) {
        fb.drawTexture(new PVector(0, 0, 1), new PVector(Utils.getX(), 0, 1), new PVector(0, Utils.getY(), 1));
        // }
        gl.glBlendFunc(glc.GL_SRC_ALPHA(), glc.GL_ONE_MINUS_SRC_ALPHA());
        CoreRenderer.engine.enableBlend();
        keyboardPolygon.prepareAndDraw(
                new PVector(keyboardPolygonPosition.x, keyboardPolygonPosition.y, keyboardPolygonPosition.z),
                new PVector(keyboardPolygonPosition.x + keyboardPolygonSize, keyboardPolygonPosition.y, keyboardPolygonPosition.z),
                new PVector(keyboardPolygonPosition.x, keyboardPolygonPosition.y + keyboardPolygonSize, keyboardPolygonPosition.z)
        );
        if (simplePolygonVisible) {
            float animationPosition = (animationMillis / 100.0f + 100.0f);
            simplePolygon.prepareAndDraw(animationPosition * Utils.getKx(), animationPosition * Utils.getKy(), 70 * Utils.getKx(), 1.1f);
        }
        if (one_pos != null) {
            one.prepareAndDraw(one_pos.x, one_pos.y, 100 * Utils.getKx(), 2);
        }
        if (two_pos != null) {
            two.prepareAndDraw(two_pos.x, two_pos.y, 100 * Utils.getKx(), 2);
        }
        CoreRenderer.engine.disableBlend();
    }

    @Override
    public void onResume() {
        audioPlayer.resume();
    }

    @Override
    public void onPause() {
        audioPlayer.pauseMusic();
    }

    private void updateKeyboardPolygon(float dtMillis) {
        float delta = keyboardPolygonSpeed * dtMillis / (1000.0f / 120.0f);
        if (KeyboardProcessor.isKeyPressed("W")) {
            keyboardPolygonPosition.y -= delta;
            engine.disableMouseCursor();
        }
        if (KeyboardProcessor.isKeyPressed("S")) {
            engine.enableMouseCursor();
            engine.setMousePosition(100, 100);
            engine.enableMouseCursor();
            keyboardPolygonPosition.y += delta;
        }
        if (KeyboardProcessor.isKeyPressed("A")) {
            keyboardPolygonPosition.x -= delta;
        }
        if (KeyboardProcessor.isKeyPressed("D")) {
            keyboardPolygonPosition.x += delta;
        }

        float maxX = Math.max(0, Utils.getX() - keyboardPolygonSize);
        float maxY = Math.max(0, Utils.getY() - keyboardPolygonSize);
        keyboardPolygonPosition.x = Math.max(0, Math.min(keyboardPolygonPosition.x, maxX));
        keyboardPolygonPosition.y = Math.max(0, Math.min(keyboardPolygonPosition.y, maxY));
    }

    private PImage redraw(List<Object> params) {
        PImage image = new PImage(200, 200);
        image.background(255, 0, 255, 255);
        return image;
    }

    private PImage redraw_polig(List<Object> params) {
        PFont font = PFont.fromAsset("W95font.otf");
        PImage image = new PImage(200, 200);
        image.fill(255);
        image.clear();
        image.drawSector(100, 100, 40, 0, 90, true);
        image.setFont(font);
        image.textSize(90);
        image.text("test", 0, 0);
        return image;
    }

    private PImage redrawKeyboardPolygon(List<Object> params) {
        PImage image = new PImage(200, 200);
        image.clear();
        image.fill(40, 200, 120, 255);
        image.drawSector(100, 100, 90, 0, 360, true);
        image.fill(255, 255, 255, 255);
        image.drawSector(70, 70, 18, 0, 360, true);
        // PFont font = PFont.fromAsset("W95font.otf");
        // image.setFont(font);
        image.textSize(50);
        image.text("text", 10, 10);
        image.stroke(0);
        image.strokeWeight(5);
        image.line(0, 0, 200, 200);
        return image;
    }
}
