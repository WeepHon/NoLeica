package dev.local.noleica.modern;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/** Camera 6.3.006820.4: runtime-only CV LUT and shading hooks. */
public final class NoLeicaModule extends XposedModule {
    private int lut;
    private boolean scenes;
    private final java.util.Map<Object,Boolean> sceneFilters=java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private void mapScenes(ClassLoader cl) {
        try {
            Class<?> entry=cl.loadClass("N2.J");
            java.lang.reflect.Field files=entry.getDeclaredField("c");
            files.setAccessible(true);
            hook(cl.loadClass("N2.I").getDeclaredMethod("c",entry,boolean.class,int.class,int.class)).intercept(c->{
                Object result=c.proceed();
                if(result!=null && c.getArg(0)!=null){
                    String[] ids=(String[])files.get(c.getArg(0));
                    boolean match=ids!=null && ids.length>0 && ids[0]!=null && ids[0].matches("lut_cvstyle_(?:(?:zizhan|fuxi|bixi)_)?(?:food|human|night|plants|sunrise_sunset)");
                    if(match)sceneFilters.put(result,true);else sceneFilters.remove(result);
                }
                return result;
            });
        }catch(Exception | LinkageError ex){log(5,"NoLeica","Scene mapping unavailable",ex);}
    }
    private final java.util.Set<String> seen = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private void once(String message) {
        if (seen.add(message)) log(4,"NoLeica",message);
    }
    private final java.util.Map<String,String> last = new java.util.concurrent.ConcurrentHashMap<>();
    private void changed(String key,Object value){
        String s=String.valueOf(value);
        if(!s.equals(last.put(key,s))) log(4,"NoLeica",key+"="+s);
    }
    private void requests(ClassLoader cl, android.content.SharedPreferences p) {
        boolean classic=p.getBoolean("classic",false), vivid=p.getBoolean("vivid",false);
        boolean ai=p.getBoolean("ai",false), skin=p.getBoolean("skin",false);
        boolean smooth=p.getBoolean("smooth",false), trace=p.getBoolean("trace",false);
        if(trace) try {
            java.lang.reflect.Method m=cl.loadClass("com.android.camera.data.data.h").getDeclaredMethod("o");
            if(m.getReturnType()==int.class && java.lang.reflect.Modifier.isStatic(m.getModifiers()))
                hook(m).intercept(c->{Object r=c.proceed(); changed("Internal CvType",r); return r;});
        } catch(Exception | LinkageError ex){log(5,"NoLeica","CvType unavailable",ex);}
        if (classic || vivid || trace) try {
            Class<?> key=cl.loadClass("v8.x");
            java.lang.reflect.Field field=cl.loadClass("v8.s").getDeclaredField("L");
            field.setAccessible(true);
            java.lang.reflect.Method name=key.getDeclaredMethod("b");
            name.setAccessible(true);
            hook(cl.loadClass("e8.a1").getDeclaredMethod("a",key,Object.class)).intercept(c->{
                Object k=c.getArg(0), value=c.getArg(1);
                if (k!=null && value instanceof Byte && k==field.get(null) &&
                        "com.xiaomi.sessionparams.stylizationType".equals(name.invoke(k))) {
                    int mode=(Byte)value;
                    if ((mode==1 && classic)||(mode==0 && vivid)) {
                        once("Omitted stylizationType="+mode);
                        return null;
                    }
                    if(trace) once("Session stylizationType="+mode);
                }
                return c.proceed();
            });
        } catch(Exception | LinkageError ex){log(5,"NoLeica","Session mapping unavailable",ex);}
        if(ai || skin || smooth || trace) try {
            hook(android.hardware.camera2.CaptureRequest.Builder.class.getDeclaredMethod("set",
                    android.hardware.camera2.CaptureRequest.Key.class,Object.class)).intercept(c->{
                Object key=c.getArg(0),v=c.getArg(1);
                if(key==null || v==null)return c.proceed();
                String n=((android.hardware.camera2.CaptureRequest.Key<?>)key).getName();
                boolean enabled;
                switch(n){
                    case "xiaomi.ai.asd.aiieEnable": enabled=ai;break;
                    case "xiaomi.beauty.skinColorRatio":
                    case "xiaomi.beauty.skinColorStrength": enabled=skin;break;
                    case "xiaomi.beauty.skinSmoothRatio": enabled=smooth;break;
                    default:return c.proceed();
                }
                Object off;
                if(v instanceof Boolean)off=Boolean.FALSE;
                else if(v instanceof Integer)off=Integer.valueOf(0);
                else if(v instanceof Byte)off=Byte.valueOf((byte)0);
                else if(v instanceof Float)off=Float.valueOf(0f);
                else return c.proceed();
                Object result=enabled?c.proceed(new Object[]{key,off}):c.proceed();
                if(trace)changed("Request "+n,v+" -> "+(enabled?off:v));
                if(!enabled)return result;
                once("Requested off: "+n);
                return result;
            });
        } catch(Exception | LinkageError ex){log(5,"NoLeica","Request mapping unavailable",ex);}
        if(trace)try {
            hook(cl.loadClass("p6.i").getDeclaredMethod("y",cl.loadClass("pf.s"),
                android.hardware.camera2.CaptureResult.class,android.hardware.camera2.CameraCharacteristics.class,
                String.class,java.util.function.IntFunction.class)).intercept(c->{
                    log(4,"NoLeica","Parallel finish callback entered");
                    android.hardware.camera2.CaptureResult r=(android.hardware.camera2.CaptureResult)c.getArg(1);
                    if(r!=null)try {
                        log(4,"NoLeica","CaptureResult frame="+r.getFrameNumber()+" edge="+r.get(android.hardware.camera2.CaptureResult.EDGE_MODE)+" noise="+r.get(android.hardware.camera2.CaptureResult.NOISE_REDUCTION_MODE));
                    }catch(RuntimeException ex){once("Result metadata unavailable");}
                    return c.proceed();
                });
        }catch(Exception | LinkageError ex){log(5,"NoLeica","Parallel callback unavailable",ex);}
    }
    private void camera2(boolean edge, boolean noise, boolean trace) throws Exception {
        Class<android.hardware.camera2.CaptureRequest.Builder> type = android.hardware.camera2.CaptureRequest.Builder.class;
        hook(type.getDeclaredMethod("build")).intercept(chain -> {
            android.hardware.camera2.CaptureRequest.Builder b = type.cast(chain.getThisObject());
            android.hardware.camera2.CaptureRequest.Key<Integer> e = android.hardware.camera2.CaptureRequest.EDGE_MODE;
            android.hardware.camera2.CaptureRequest.Key<Integer> n = android.hardware.camera2.CaptureRequest.NOISE_REDUCTION_MODE;
            Integer oldE = b.get(e), oldN = b.get(n);
            try {
                if (edge && oldE != null) b.set(e, 0);
                if (noise && oldN != null) b.set(n, 0);
                Object built=chain.proceed();
                if(trace && built instanceof android.hardware.camera2.CaptureRequest)try {
                    android.hardware.camera2.CaptureRequest r=(android.hardware.camera2.CaptureRequest)built;
                    changed("Built edge",oldE+" -> "+r.get(e));
                    changed("Built noise",oldN+" -> "+r.get(n));
                }catch(RuntimeException ex){once("Request metadata unavailable");}
                return built;
            } finally {
                if (edge && oldE != null) b.set(e, oldE);
                if (noise && oldN != null) b.set(n, oldN);
            }
        });
    }
    private void installLut(ClassLoader loader) {
        try {
            Class<?> cv = loader.loadClass("com.android.camera2.compat.theme.custom.cv.filter.CvStyleFilterRender");
            java.lang.reflect.Field filter = cv.getDeclaredField("mFilter");
            filter.setAccessible(true);
            if (!filter.getType().getName().equals("N2.K")) return;
            java.lang.reflect.Field fragment = filter.getType().getDeclaredField("c");
            fragment.setAccessible(true);
            String mix = "outColor = mix(textureColor, vec4(filterColor.rgb, textureColor.w), strength);";
            hook(cv.getDeclaredMethod("initFilter", android.content.Context.class)).intercept(chain -> {
                Object instance = filter.get(chain.getThisObject());
                boolean isScene=scenes && sceneFilters.containsKey(instance);
                int reduction=isScene ? 100 : lut;
                if(reduction==0)return chain.proceed();
                String src = instance == null ? null : (String) fragment.get(instance);
                if (src == null || !src.contains(mix) || !src.contains("sampler3D inputImageTexture2")) {
                    log(5, "NoLeica", "Unknown CV LUT; unchanged");
                    return chain.proceed();
                }
                fragment.set(instance, src.replace(mix, mix.replace(", strength)", ", strength * " + ((100-reduction)/100f) + ")")));
                try {
                    Object result = chain.proceed();
                    once((isScene ? "Scene LUT" : "CV LUT")+" reduction="+reduction);
                    return result;
                } finally {
                    fragment.set(instance, src);
                }
            });
            log(4, "NoLeica", "CV LUT hook installed");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            log(5, "NoLeica", "CV LUT unavailable", e);
        }
    }
    public NoLeicaModule() { super(); }

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        super.onModuleLoaded(param);
        log(4, "NoLeica", "Loaded: " + param.getProcessName());
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        super.onPackageReady(param);
        if ("com.android.camera".equals(param.getPackageName())) {
            boolean shading;
            try {
                android.content.SharedPreferences p = getRemotePreferences("camera");
                requests(param.getClassLoader(),p);
                scenes=p.getBoolean("scenes",false);
                if(scenes)mapScenes(param.getClassLoader());
                lut = Math.max(0, Math.min(100,p.getInt("lut",0)));
                shading = p.getBoolean("shade",false);
                boolean e = p.getBoolean("edge",false), n = p.getBoolean("noise",false);
                boolean trace=p.getBoolean("trace",false);
                if (e || n || trace) try { camera2(e,n,trace); } catch (Exception ex) { log(5,"NoLeica","Camera2 unavailable",ex); }
            } catch (RuntimeException ex) { log(5,"NoLeica","No preferences",ex); return; }
            if (lut > 0 || scenes) installLut(param.getClassLoader());
            if (!shading) return;
            try {
                Class<?> renderer = param.getClassLoader().loadClass(
                    "com.android.camera2.compat.theme.custom.cv.filter.CvShadingRender");
                java.lang.reflect.Method shader = renderer.getDeclaredMethod("getFragShaderString");
                if (shader.getReturnType() != String.class) return;
                hook(shader).intercept(chain -> {
                    String source = (String) chain.proceed();
                    String line = "color = colorDark(color, uv);";
                    if (source == null || !source.contains(line) || !source.contains("texture(text_source, uv")) {
                        log(5, "NoLeica", "Unknown shader; unchanged");
                        return source;
                    }
                    log(4, "NoLeica", "CV shading removed");
                    return source.replace(line, "");
                });
                log(4, "NoLeica", "CV shading hook installed");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                log(5, "NoLeica", "Renderer unavailable", e);
            }
        }
    }
}
