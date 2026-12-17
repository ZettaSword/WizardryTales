package astramusfate.wizardry_tales.client;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Reflection bridge to Vosk classes bundled inside Wizardry Tales. */
public final class VoiceVoskAdapter {
    private VoiceVoskAdapter() { }

    public static final class Model {
        private final Object delegate;

        public Model(String modelPath) throws Exception {
            Class<?> modelClass = load("org.vosk.Model");
            Constructor<?> constructor = modelClass.getConstructor(String.class);
            this.delegate = constructor.newInstance(modelPath);
        }

        public void close() throws Exception {
            invoke(delegate, "close", new Class<?>[0]);
        }
    }

    public static final class Recognizer {
        private final Object delegate;

        public Recognizer(Model model, float sampleRate, String grammar) throws Exception {
            Object modelObject = model.delegate;
            Class<?> recognizerClass = load("org.vosk.Recognizer");
            Constructor<?> constructor;
            Object[] arguments;
            if (grammar != null) {
                try {
                    constructor = recognizerClass.getConstructor(modelObject.getClass(), float.class, String.class);
                    arguments = new Object[] {modelObject, sampleRate, grammar};
                } catch (NoSuchMethodException ignored) {
                    constructor = recognizerClass.getConstructor(modelObject.getClass(), float.class);
                    arguments = new Object[] {modelObject, sampleRate};
                }
            } else {
                constructor = recognizerClass.getConstructor(modelObject.getClass(), float.class);
                arguments = new Object[] {modelObject, sampleRate};
            }
            this.delegate = constructor.newInstance(arguments);
        }

        public void setMaxAlternatives(int count) throws Exception {
            invoke(delegate, "setMaxAlternatives", new Class<?>[] {int.class}, count);
        }

        public boolean acceptWaveForm(byte[] data, int length) throws Exception {
            return (Boolean) invoke(delegate, "acceptWaveForm", new Class<?>[] {byte[].class, int.class}, data, length);
        }

        public String getResult() throws Exception {
            return (String) invoke(delegate, "getResult", new Class<?>[0]);
        }

        public String getPartialResult() throws Exception {
            return (String) invoke(delegate, "getPartialResult", new Class<?>[0]);
        }

        public String getFinalResult() throws Exception {
            return (String) invoke(delegate, "getFinalResult", new Class<?>[0]);
        }

        public void close() throws Exception {
            invoke(delegate, "close", new Class<?>[0]);
        }
    }

    private static Class<?> load(String className) throws ClassNotFoundException {
        return Class.forName(className, true, VoiceVoskAdapter.class.getClassLoader());
    }

    private static Object invoke(Object target, String methodName, Class<?>[] parameterTypes, Object... arguments) throws Exception {
        Method method = target.getClass().getMethod(methodName, parameterTypes);
        return method.invoke(target, arguments);
    }
}
