package nif.enums;

import java.io.IOException;
import java.nio.ByteBuffer;

import nif.ByteConvert;

public enum BSLightingShaderType implements BSShaderTypeI
{
	/**
	 <enum name="BSLightingShaderPropertyShaderType" storage="uint">
	        Values for configuring the shader type in a BSLightingShaderProperty
	        <option value="0" name="Default"></option>
	        <option value="1" name="Environment Map">Enables EnvMap Mask(TS6), EnvMap Scale</option>
	        <option value="2" name="Glow Shader">Enables Glow(TS3)</option>
	        <option value="3" name="Heightmap">Enables Height(TS4)</option>
	        <option value="4" name="Face Tint">Enables SubSurface(TS3), Detail(TS4), Tint(TS7)</option>
	        <option value="5" name="Skin Tint">Enables Skin Tint Color</option>
	        <option value="6" name="Hair Tint">Enables Hair Tint Color</option>
	        <option value="7" name="Parallax Occ Material">Enables Height(TS4), Max Passes, Scale.  Unused?</option>
	        <option value="8" name="World Multitexture"></option>
	        <option value="9" name="WorldMap1"></option>
	        <option value="10" name="Unknown/Unused"></option>
	        <option value="11" name="MultiLayer Parallax">Enables EnvMap Mask(TS6), Layer(TS7), Parallax Layer Thickness, Parallax Refraction Scale, Parallax Inner Layer U Scale, Parallax Inner Layer V Scale, EnvMap Scale</option>
	        <option value="12" name="Unknown/Unused"></option>
	        <option value="13" name="WorldMap2"></option>
	        <option value="14" name="Sparkle/Snow">Enables SparkleParams</option>
	        <option value="15" name="WorldMap3"></option>
	        <option value="16" name="Eye Envmap">Enables EnvMap Mask(TS6), Eye EnvMap Scale</option>
	        <option value="17" name="Unknown/Unused"></option>
	        <option value="18" name="WorldMap4"></option>
	        <option value="19" name="World LOD Multitexture"></option>
	    </enum>

	 */
	
	ST_Default (0), //"></option>
	ST_EnvironmentMap (1), //">Enables EnvMap Mask(TS6), EnvMap Scale</option>
	ST_GlowShader (2), //">Enables Glow(TS3)</option>
	ST_Heightmap (3), //">Enables Height(TS4)</option>
	ST_Facegen (4), //">Enables SubSurface(TS3), Detail(TS4), Tint(TS7)</option>
	ST_SkinTint (5), //">Enables Skin Tint Color</option>
	ST_HairTint (6), //">Enables Hair Tint Color</option>
	ST_ParallaxOccMaterial (7), //">Enables Height(TS4), Max Passes, Scale.  Unused?</option>
	ST_WorldMultitexture (8), //"></option>
	ST_WorldMap1 (9), //"></option>
	ST_UnknownUnused1 (10), //"></option>
	ST_MultiLayerParallax (11), //">Enables EnvMap Mask(TS6), Layer(TS7), Parallax Layer Thickness, Parallax Refraction Scale, Parallax Inner Layer U Scale, Parallax Inner Layer V Scale, EnvMap Scale</option>
	ST_UnknownUnused2 (12), //"></option>
	ST_WorldMap2 (13), //"></option>
	ST_SparkleSnow (14), //">Enables SparkleParams</option>
	ST_WorldMap3 (15), //"></option>
	ST_EyeEnvmap (16), //">Enables EnvMap Mask(TS6), Eye EnvMap Scale</option>
	ST_UnknownUnused3 (17), //"></option>
	ST_WorldMap4 (18), //"></option>
	ST_WorldLODMultitexture (19); //"></option>

	public int type;
	private BSLightingShaderType(int type) 
	{
		this.type = type;
	}
	@Override
	public int getType() {
		return type;
	}
	public static BSLightingShaderType load(ByteBuffer stream) throws IOException
	{
		int t = ByteConvert.readInt(stream);
		if(t < 20)
			return BSLightingShaderType.values()[t];
		
		for (BSLightingShaderType st : BSLightingShaderType.values())
			if (st.type == t)
				return st;
		
		System.out.println("Bad BSLightingShaderType " + t);
		return null;
	}
	
	
	
	public static class  BSShaderCRC32 { 
		public long	
		// Lighting + Effect
		// SF1
		ZBUFFER_TEST = 1740048692L,
		SKINNED = 3744563888L,
		ENVMAP = 2893749418L,
		VERTEX_ALPHA = 2333069810L,
		GRAYSCALE_TO_PALETTE_COLOR = 442246519L,
		DECAL = 3849131744L,
		DYNAMIC_DECAL = 1576614759L,
		HAIRTINT = 1264105798L,
		SKIN_TINT = 1483897208L,
		EMIT_ENABLED = 2262553490L,
		REFRACTION = 1957349758L,
		REFRACTION_FALLOFF = 902349195L,
		RGB_FALLOFF = 3448946507L,
		EXTERNAL_EMITTANCE = 2150459555L,
		// SF2
		ZBUFFER_WRITE = 3166356979L,
		GLOWMAP = 2399422528L,
		TWO_SIDED = 759557230L,
		VERTEXCOLORS = 348504749L,
		NOFADE = 2994043788L,
		LOD_OBJECTS = 2896726515L,
		// Lighting only
		PBR = 731263983L,
		FACE = 314919375L,
		CAST_SHADOWS = 1563274220L,
		MODELSPACENORMALS = 2548465567L,
		TRANSFORM_CHANGED = 3196772338L,
		INVERTED_FADE_PATTERN = 3030867718L,
		// Effect only
		EFFECT_LIGHTING = 3473438218L,
		FALLOFF = 3980660124L,
		SOFT_EFFECT = 3503164976L,
		GRAYSCALE_TO_PALETTE_ALPHA = 2901038324L,
		WEAPON_BLOOD = 2078326675L,
		NO_EXPOSURE = 3707406987L;
	};

	 
}
