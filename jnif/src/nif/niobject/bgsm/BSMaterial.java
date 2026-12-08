package nif.niobject.bgsm;

import java.io.IOException;
import java.nio.ByteBuffer;

import nif.ByteConvert;
import nif.compound.NifColor3;

/**
 * nifxml now has this covered
 */
public abstract class BSMaterial
{
	/** BGSM & BGEM shared variables
		see https://github.com/fo76utils/nifskope/blob/develop/src/io/material.h
        
        
    <bitflags name="Fallout76MaterialPropertyFlags1" storage="ushort" versions="#F76#">
        Fallout 76 Common Material Property Flags
        <option bit="0" name="Tile_U" />
        <option bit="1" name="Tile_V" />
        <option bit="2" name="Alpha_Blend" />
        <option bit="3" name="Alpha_Test" />
        <option bit="4" name="ZBuffer_Write" />
        <option bit="5" name="ZBuffer_Test" />
        <option bit="6" name="Screen_Space_Reflections" />
        <option bit="7" name="WetnessControl_SSR" />
        <option bit="8" name="Decal" />
        <option bit="9" name="Double_Sided" />
        <option bit="10" name="Decal_No_Fade" />
        <option bit="11" name="Non_Occluder" />
        <option bit="12" name="Refraction" />
        <option bit="13" name="Refraction_Falloff" />
        <option bit="14" name="Environment_Mapping" />
        <option bit="15" name="Grayscale_To_Palette_Color" />
    </bitflags>

    <bitflags name="Fallout76MaterialPropertyFlags2" storage="uint" versions="#F76#">
        Fallout 76 Shader Material Property Flags
        <option bit="0" name="Enable_Editor_Alpha_Ref" />
        <option bit="1" name="Translucency" />
        <option bit="2" name="Translucency_Thick_Object" />
        <option bit="3" name="Translucency_Mix_Albedo_With_SS_Color" />
        <option bit="4" name="Specular" />
        <option bit="5" name="PBR" />
        <option bit="6" name="Custom_Porosity" />
        <option bit="7" name="Anisotropic_Lighting" />
        <option bit="8" name="Emit_Enabled" />
        <option bit="9" name="Model_Space_Normals" />
        <option bit="10" name="External_Emittance" />
        <option bit="11" name="Use_Adaptive_Emissive" />
        <option bit="12" name="Receive_Shadows" />
        <option bit="13" name="Hide_Secret" />
        <option bit="14" name="Cast_Shadows" />
        <option bit="15" name="Dissolve_Fade" />
        <option bit="16" name="Assume_Shadowmask" />
        <option bit="17" name="Glow_Map" />
        <option bit="18" name="Hair" />
        <option bit="19" name="Tree" />
        <option bit="20" name="FaceGen" />
        <option bit="21" name="Skin_Tint" />
        <option bit="22" name="Tessellate" />
        <option bit="23" name="Skew_Specular_Alpha" />
        <option bit="24" name="Terrain" />
        <option bit="25" name="Rim_Lighting" />
        <option bit="26" name="Subsurface_Lighting" />
        <option bit="27" name="Back_Lighting" />
        <option bit="28" name="Window_Environment_Mapping" />
        <option bit="29" name="Eye_Environment_Mapping" />
    </bitflags>


  <enum name="AlphaFunction" storage="ushort" prefix="ALPHA">
        Describes alpha blend modes for NiAlphaProperty.
        <option value="0" name="ONE" />
        <option value="1" name="ZERO" />
        <option value="2" name="SRC_COLOR" />
        <option value="3" name="INV_SRC_COLOR" />
        <option value="4" name="DEST_COLOR" />
        <option value="5" name="INV_DEST_COLOR" />
        <option value="6" name="SRC_ALPHA" />
        <option value="7" name="INV_SRC_ALPHA" />
        <option value="8" name="DEST_ALPHA" />
        <option value="9" name="INV_DEST_ALPHA" />
        <option value="10" name="SRC_ALPHA_SATURATE" />
    </enum>


		 */
 

 
	
	//https://github.com/fo76utils/nifskope/blob/develop/src/io/material.h
	//BGSM & BGEM shared variables
	public int Version = 0;
	public int tileFlags = 0;
	public boolean bTileU = false;
	public boolean bTileV = false;
	public float fUOffset;
	public float fVOffset;
	public float fUScale = 1.0f;
	public float fVScale = 1.0f;
	public float fAlpha =1.0f;
	public byte bAlphaBlend;
	public int iAlphaSrc;
	public int iAlphaDst;
	public int iAlphaTestRef = 255;;
	public byte bAlphaTest;
	public short bZBufferWrite = 1;
	public byte bZBufferTest = 1;
	public byte bScreenSpaceReflections;
	public byte bWetnessControl_ScreenSpaceReflections;
	public byte bDecal;
	public byte bTwoSided;
	public byte bDecalNoFade;
	public byte bNonOccluder;
	public byte bRefraction;
	public byte bRefractionFalloff;
	public float fRefractionPower;
	public byte bEnvironmentMapping;
	public float fEnvironmentMappingMaskScale = 1.0f;
	public byte bGrayscaleToPaletteColor = 1;
	public byte ucMaskWrites = 63;
		
	// Variable below are NOT read in at the BSMaterial level, but are shared for child classes
	public NifColor3 cEmittanceColor = new NifColor3( 0.0f, 0.0f, 0.0f );

	public byte bGlowmap = 0;

	public float fLumEmittance = 100.0f;
	public float fAdaptativeEmissive_ExposureOffset = 13.5f;
	public float fAdaptativeEmissive_FinalExposureMin = 2.0f;
	public float fAdaptativeEmissive_FinalExposureMax = 3.0f;
	
 
	public void readFile(ByteBuffer stream) throws IOException
	{
		//https://github.com/fo76utils/nifskope/blob/develop/src/io/materialfile.cpp
		Version = ByteConvert.readInt(stream);
		tileFlags = ByteConvert.readInt(stream);

		bTileU = (tileFlags & 0x2) != 0;
		bTileV = (tileFlags & 0x1) != 0;

		fUOffset = ByteConvert.readFloat(stream);
		fVOffset = ByteConvert.readFloat(stream);
		fUScale = ByteConvert.readFloat(stream);
		fVScale = ByteConvert.readFloat(stream);

		fAlpha = ByteConvert.readFloat(stream);
		bAlphaBlend = ByteConvert.readByte(stream);
		iAlphaSrc = ByteConvert.readInt(stream);
		iAlphaDst = ByteConvert.readInt(stream);
		iAlphaTestRef = ByteConvert.readUnsignedByte(stream);
		bAlphaTest = ByteConvert.readByte(stream);
		bZBufferWrite = ByteConvert.readByte(stream);
		bZBufferTest = ByteConvert.readByte(stream);
		bScreenSpaceReflections = ByteConvert.readByte(stream);
		bWetnessControl_ScreenSpaceReflections = ByteConvert.readByte(stream);
		bDecal = ByteConvert.readByte(stream);
		bTwoSided = ByteConvert.readByte(stream);
		bDecalNoFade = ByteConvert.readByte(stream);
		bNonOccluder = ByteConvert.readByte(stream);
		bRefraction = ByteConvert.readByte(stream);
		bRefractionFalloff = ByteConvert.readByte(stream);
		fRefractionPower = ByteConvert.readFloat(stream);
		bEnvironmentMapping = ByteConvert.readByte(stream);
		
		if (Version < 10) {			
			fEnvironmentMappingMaskScale = ByteConvert.readFloat(stream);             
        } 
		
		bGrayscaleToPaletteColor = ByteConvert.readByte(stream);
		
		if (Version >= 6) {
			ucMaskWrites = ByteConvert.readByte(stream);
		}
				
	}
	
}
