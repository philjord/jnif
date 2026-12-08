package nif.niobject.bs;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import nif.ByteConvert;
import nif.NifVer;
import nif.compound.BSVertexData;
import nif.compound.NifTriangle;
import nif.niobject.NiTriBasedGeom;
import nif.tools.FP16;

/**
 * <!-- Fallout 4 Geometry -->
    
    <niobject name="BSTriShape" inherit="NiAVObject" module="BSMain" versions="#SSE# #FO4# #F76#">
        Fallout 4 Tri Shape
        <field name="Bounding Sphere" type="NiBound" />
        <field name="Bound Min Max" type="float" length="6" vercond="#BS_GTE_F76#" />
        <field name="Skin" type="Ref" template="NiObject" />
        <field name="Shader Property" type="Ref" template="BSShaderProperty" />
        <field name="Alpha Property" type="Ref" template="NiAlphaProperty" />
        <field name="Vertex Desc" type="BSVertexDesc" />
        <field name="Num Triangles" type="uint" vercond="#BS_GTE_130#" />
        <field name="Num Triangles" type="ushort" vercond="#NI_BS_LT_FO4#" />
        <field name="Num Vertices" type="ushort" />
        <field name="Data Size" type="uint" calc="((Vertex Desc #BITAND# 0xF) #MUL# Num Vertices #MUL# 4) #ADD# (Num Triangles #MUL# 6)" />
        <field name="Vertex Data" type="BSVertexData" length="Num Vertices" arg="Vertex Desc #RSH# 44" cond="Data Size #GT# 0" vercond="#BS_GTE_130#" />
        <field name="Vertex Data" type="BSVertexDataSSE" length="Num Vertices" arg="Vertex Desc #RSH# 44" cond="Data Size #GT# 0" vercond="#BS_SSE#" />
        <field name="Triangles" type="Triangle" length="Num Triangles" cond="Data Size #GT# 0" />
        <field name="Particle Data Size" type="uint" calc="(Num Vertices #MUL# 6) #ADD# (Num Triangles #MUL# 3)" vercond="#BS_SSE#" />
        <field name="Particle Vertices" type="HalfVector3" length="Num Vertices" cond="Particle Data Size #GT# 0" vercond="#BS_SSE#" />
        <field name="Particle Normals" type="HalfVector3" length="Num Vertices" cond="Particle Data Size #GT# 0" vercond="#BS_SSE#" />
        <field name="Particle Triangles" type="Triangle" length="Num Triangles" cond="Particle Data Size #GT# 0" vercond="#BS_SSE#" />
    </niobject>
    
    
    
    
 */
public class BSTriShape extends NiTriBasedGeom {
	public static boolean		LOAD_OPTIMIZED		= true;
	public static boolean		LOAD_MEGA_OPTIMIZED	= false;
	
	//FIXME: set the conversion correct and see what breaks
	//https://github.com/fo76utils/nifskope/blob/develop/src/glview.h#L139
	// Starfield: 1 unit = 1 meter
	// older games: 64 units = 1 yard = 0.9144 m
	// the truth finally after all these long years is ES_TO_METERS_SCALE	= 0.9144f / 64f;
	// = 0.0142875 (note 6 feet = 2 yards = 128 units = 1.8288m = normal person)
	
	// Fallout modular dungeon sections are 2.56 meters (are they? possible 256 unit or 3.25m or 4 yards)
	// 128 units is 1.625m so a very short human
	// NOTE TES x,y,z goes to j3d x,z,-y
	// TES units are in fact definitively one half inch per unit!
	// NOTE!!! this constant is referred to by ConvertFromNif
	public static final float	ES_TO_METERS_SCALE	= 0.0127f;	//1 unit = 1/2 inch = 12.7mm


	public BSVertexDesc VertexDesc;
	
	public int					numTriangles;
	public int					numVertices;
	public int					dataSize;

	public BSVertexData[]		vertexData;
	public NifTriangle[]		triangles;

	//OPTIMISATION
	//public BSVertexData[] vertexData;
	public FloatBuffer			verticesOptBuf;
	public FloatBuffer			normalsOptBuf;
	public FloatBuffer			tangentsOptBuf;
	public FloatBuffer			binormalsOptBuf;
	public FloatBuffer			colorsOptBuf;
	public FloatBuffer			uVSetOptBuf;

	// per vertex, 4 floats and 4 ints
	public float[][]			BoneWeights;
	public int[][]				BoneIndices;

	//OPTIMISATION
	//public NifTriangle[] triangles;
	public int[]				trianglesOpt;

	//MEGA_OPTIMIZISATION
	public int					interleavedStride	= -1;
	public int					geoToCoordOffset	= -1;
	public int					geoToColorsOffset	= -1;
	public int					geoToNormalsOffset	= -1;
	public int					geoToTanOffset		= -1;
	public int					geoToBiTanOffset	= -1;
	public int					geoToTexCoordOffset	= -1;

	public ByteBuffer			interleavedBuffer;
	public ByteBuffer			coordBuffer;

	@Override
	public boolean readFromStream(ByteBuffer stream, NifVer nifVer) throws IOException {
		boolean success = super.readFromStream(stream, nifVer);

		VertexDesc = new BSVertexDesc(stream);
		
		numTriangles = ByteConvert.readInt(stream);
		numVertices = ByteConvert.readUnsignedShort(stream);

		dataSize = ByteConvert.readInt(stream);

		if (dataSize > 0) {
			if (LOAD_OPTIMIZED) {
				if (LOAD_MEGA_OPTIMIZED && !VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Skinned)
					&& !VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Eye_Data)) {
					int offset = 0;
					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex)) {
						geoToCoordOffset = 0;

						// TODO: pipeline can't do full yet
						// though I suspect a separate coords system to handle physics and morph would be good
						//if (vertexFormat.isSet(VertexFormat.VF_Full_Precision))
						//{
						//	offset += 3 * 4;
						//}
						//else
						{
							offset += 8;// 3 half float = 6bytes aligned on 4
						}

					}
					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_UVs)) {
						geoToTexCoordOffset = offset;
						offset += 4;// minimum alignment (2 shorts)
					}

					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)) {
						geoToNormalsOffset = offset;
						offset += 4;// minimum alignment (3 bytes)

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Tangents)) {
							geoToTanOffset = offset;
							offset += 4;// minimum alignment (3 bytes)

							geoToBiTanOffset = offset;
							offset += 4;// minimum alignment (3 bytes)
						}
					}
					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex_Colors)) {
						geoToColorsOffset = offset;
						offset += 4;// minimum alignment (4 bytes)
					}

					interleavedStride = offset;

					interleavedBuffer = ByteBuffer.allocateDirect(numVertices * interleavedStride);
					interleavedBuffer.order(ByteOrder.nativeOrder());

					BoneWeights = new float[numVertices][];
					BoneIndices = new int[numVertices][];

					for (int i = 0; i < numVertices; i++) {
						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex)) {
							interleavedBuffer.position(i * interleavedStride);
							if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Full_Precision)) {
								short x = FP16.toHalf(ByteConvert.readFloat(stream) * ES_TO_METERS_SCALE);
								short z = (short)-FP16.toHalf(ByteConvert.readFloat(stream) * ES_TO_METERS_SCALE);
								short y = FP16.toHalf(ByteConvert.readFloat(stream) * ES_TO_METERS_SCALE);

								interleavedBuffer.putShort(x);
								interleavedBuffer.putShort(y);
								interleavedBuffer.putShort(z);

								if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)
									&& VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Tangents)) {
									interleavedBuffer.position(i * interleavedStride + geoToBiTanOffset + 0);
									interleavedBuffer.put((byte)(ByteConvert.readFloat(stream) * 255));
								} else {
									ByteConvert.readFloat(stream);//discard
								}
							} else {
								short x = FP16.toHalf(FP16.toFloat(ByteConvert.readShort(stream)) * ES_TO_METERS_SCALE);
								short z = FP16
										.toHalf(-FP16.toFloat(ByteConvert.readShort(stream)) * ES_TO_METERS_SCALE);
								short y = FP16.toHalf(FP16.toFloat(ByteConvert.readShort(stream)) * ES_TO_METERS_SCALE);

								interleavedBuffer.putShort(x);
								interleavedBuffer.putShort(y);
								interleavedBuffer.putShort(z);
								if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)
									&& VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Tangents)) {
									interleavedBuffer.position(i * interleavedStride + geoToBiTanOffset + 0);
									interleavedBuffer.put((byte)(FP16.toFloat(ByteConvert.readShort(stream)) * 255));
								} else {
									ByteConvert.readUnsignedShort(stream);//discard
								}
							}
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_UVs)) {
							interleavedBuffer.position(i * interleavedStride + geoToTexCoordOffset);
							interleavedBuffer.putShort((short)ByteConvert.readUnsignedShort(stream));
							interleavedBuffer.putShort((short)ByteConvert.readUnsignedShort(stream));
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)) {
							interleavedBuffer.position(i * interleavedStride + geoToNormalsOffset);
							byte nx = ByteConvert.readByte(stream);
							byte nz = (byte)-ByteConvert.readByte(stream);
							byte ny = ByteConvert.readByte(stream);

							interleavedBuffer.put(nx);
							interleavedBuffer.put(ny);
							interleavedBuffer.put(nz);

							if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Tangents)) {
								interleavedBuffer.position(i * interleavedStride + geoToBiTanOffset + 2);
								interleavedBuffer.put((byte)-ByteConvert.readByte(stream));

								interleavedBuffer.position(i * interleavedStride + geoToTanOffset);
								byte tx = ByteConvert.readByte(stream);
								byte tz = (byte)-ByteConvert.readByte(stream);
								byte ty = ByteConvert.readByte(stream);
								interleavedBuffer.put(tx);
								interleavedBuffer.put(ty);
								interleavedBuffer.put(tz);

								interleavedBuffer.position(i * interleavedStride + geoToBiTanOffset + 1);
								interleavedBuffer.put(ByteConvert.readByte(stream));
							} else {
								ByteConvert.readByte(stream);//discard
							}
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex_Colors)) {
							interleavedBuffer.position(i * interleavedStride + geoToColorsOffset);
							interleavedBuffer.put(ByteConvert.readByte(stream));
							interleavedBuffer.put(ByteConvert.readByte(stream));
							interleavedBuffer.put(ByteConvert.readByte(stream));
							interleavedBuffer.put(ByteConvert.readByte(stream));
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Skinned)) {
							BoneWeights[i] = new float[4];
							for (int b = 0; b < 4; b++)
								BoneWeights[i][b] = FP16.toFloat(ByteConvert.readShort(stream));
							BoneIndices[i] = new int[4];
							for (int b = 0; b < 4; b++)
								BoneIndices[i][b] = ByteConvert.readUnsignedByte(stream);
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Eye_Data)) {
							//<add name="Unknown Int 2" type="uint" cond="(ARG &amp; 4096) != 0" />
							ByteConvert.readInt(stream);
						}

					}
				} else {
					verticesOptBuf = createFB(numVertices * 3);

					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_UVs)) {
						uVSetOptBuf = createFB(numVertices * 2);
					}

					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)) {
						normalsOptBuf = createFB(numVertices * 3);
						binormalsOptBuf = createFB(numVertices * 3);
						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Tangents)) {
							tangentsOptBuf = createFB(numVertices * 3);
						}
					}

					if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex_Colors)) {
						colorsOptBuf = createFB(numVertices * 4);
					}

					BoneWeights = new float[numVertices][];
					BoneIndices = new int[numVertices][];
					for (int i = 0; i < numVertices; i++) {
						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex)) {
							if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Full_Precision)) {
								verticesOptBuf.put(i * 3 + 0, ByteConvert.readFloat(stream) * ES_TO_METERS_SCALE);
								verticesOptBuf.put(i * 3 + 2, -ByteConvert.readFloat(stream) * ES_TO_METERS_SCALE);
								verticesOptBuf.put(i * 3 + 1, ByteConvert.readFloat(stream) * ES_TO_METERS_SCALE);
								if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)) {
									binormalsOptBuf.put(i * 3 + 0, ByteConvert.readFloat(stream));
								} else {
									ByteConvert.readFloat(stream);//discard
								}
							} else {
								verticesOptBuf.put(i * 3 + 0,
										FP16.toFloat(ByteConvert.readShort(stream)) * ES_TO_METERS_SCALE);
								verticesOptBuf.put(i * 3 + 2,
										-FP16.toFloat(ByteConvert.readShort(stream)) * ES_TO_METERS_SCALE);
								verticesOptBuf.put(i * 3 + 1,
										FP16.toFloat(ByteConvert.readShort(stream)) * ES_TO_METERS_SCALE);
								if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)) {
									binormalsOptBuf.put(i * 3 + 0, FP16.toFloat(ByteConvert.readShort(stream)));
								} else {
									FP16.toFloat(ByteConvert.readShort(stream));//discard
								}
							}
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_UVs)) {
							uVSetOptBuf.put(i * 2 + 0, FP16.toFloat(ByteConvert.readShort(stream)));
							uVSetOptBuf.put(i * 2 + 1, FP16.toFloat(ByteConvert.readShort(stream)));
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Normals)) {
							normalsOptBuf.put(i * 3 + 0, (ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f);
							normalsOptBuf.put(i * 3 + 2,
									-((ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f));
							normalsOptBuf.put(i * 3 + 1, (ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f);

							binormalsOptBuf.put(i * 3 + 2,
									-((ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f));
							if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Tangents)) {
								tangentsOptBuf.put(i * 3 + 0,
										(ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f);
								tangentsOptBuf.put(i * 3 + 2,
										-((ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f));
								tangentsOptBuf.put(i * 3 + 1,
										(ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f);

								binormalsOptBuf.put(i * 3 + 1,
										(ByteConvert.readUnsignedByte(stream) / 255.0f) * 2.0f - 1.0f);
							}
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Vertex_Colors)) {
							colorsOptBuf.put(i * 4 + 0, ByteConvert.readUnsignedByte(stream) / 255f);
							colorsOptBuf.put(i * 4 + 1, ByteConvert.readUnsignedByte(stream) / 255f);
							colorsOptBuf.put(i * 4 + 2, ByteConvert.readUnsignedByte(stream) / 255f );
							colorsOptBuf.put(i * 4 + 3, ByteConvert.readUnsignedByte(stream) / 255f);
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Skinned)) {
							BoneWeights[i] = new float[4];
							for (int b = 0; b < 4; b++)
								BoneWeights[i][b] = FP16.toFloat(ByteConvert.readShort(stream));
							BoneIndices[i] = new int[4];
							for (int b = 0; b < 4; b++)
								BoneIndices[i][b] = ByteConvert.readUnsignedByte(stream);
						}

						if (VertexDesc.isVertexAttributeSet(BSVertexDesc.VF_Eye_Data)) {
							//<add name="Unknown Int 2" type="uint" cond="(ARG &amp; 4096) != 0" />
							ByteConvert.readInt(stream);
						}
					}

				}

				trianglesOpt = new int[numTriangles * 3];
				for (int i = 0; i < numTriangles; i++) {
					trianglesOpt[i * 3 + 0] = ByteConvert.readUnsignedShort(stream);
					trianglesOpt[i * 3 + 1] = ByteConvert.readUnsignedShort(stream);
					trianglesOpt[i * 3 + 2] = ByteConvert.readUnsignedShort(stream);
				}

			} else {
				vertexData = new BSVertexData[numVertices];
				for (int v = 0; v < numVertices; v++) {
					vertexData[v] = new BSVertexData(VertexDesc, stream);
					//System.out.println("" + v + " " + vertexData[v]);
				}

				triangles = new NifTriangle[numTriangles];
				for (int t = 0; t < numTriangles; t++) {
					triangles[t] = new NifTriangle(stream);
					//System.out.println("" + t + " " + triangles[t]);
				}
			}
		} else {
			//System.out.println("BSTrishape " + this.translation + " : " + this.radius);
			//System.out.println("format " + format);
		}

		return success;
	}

	public static FloatBuffer createFB(int l) {
		ByteBuffer bb = ByteBuffer.allocateDirect(l * 4);
		bb.order(ByteOrder.nativeOrder());
		return bb.asFloatBuffer();

	}

	/**
	 
      <bitflags name="VertexAttribute" storage="ushort" prefix="VF" versions="#SSE# #FO4# #F76#">
        The bits of BSVertexDesc that describe the enabled vertex attributes.
        <option bit="0" name="Vertex" />
        <option bit="1" name="UVs" />
        <option bit="2" name="UVs_2" />
        <option bit="3" name="Normals" />
        <option bit="4" name="Tangents" />
        <option bit="5" name="Vertex_Colors" />
        <option bit="6" name="Skinned" />
        <option bit="7" name="Land_Data" />
        <option bit="8" name="Eye_Data" />
        <option bit="9" name="Instance" />
        <option bit="10" name="Full_Precision" />
    </bitflags>

    <bitfield name="BSVertexDesc" storage="uint64" versions="#SSE# #FO4# #F76#">
        <member width="4" pos="0" mask="0xF" name="Vertex Data Size" type="uint" />
        <member width="4" pos="4" mask="0xF0" name="Dynamic Vertex Size" type="uint" />
        <member width="4" pos="8" mask="0xF00" name="UV1 Offset" type="uint" />
        <member width="4" pos="12" mask="0xF000" name="UV2 Offset" type="uint" />
        <member width="4" pos="16" mask="0xF0000" name="Normal Offset" type="uint" />
        <member width="4" pos="20" mask="0xF00000" name="Tangent Offset" type="uint" />
        <member width="4" pos="24" mask="0xF000000" name="Color Offset" type="uint" />
        <member width="4" pos="28" mask="0xF0000000" name="Skinning Data Offset" type="uint" />
        <member width="4" pos="32" mask="0xF00000000" name="Landscape Data Offset" type="uint" />
        <member width="4" pos="36" mask="0xF000000000" name="Eye Data Offset" type="uint" />
        <member width="4" pos="40" mask="0xF0000000000" name="Unused 01" type="uint" />
        <member width="12" pos="44" mask="0xFFF00000000000" name="Vertex Attributes" type="VertexAttribute" />
    </bitfield>
	 */
	public static class BSVertexDesc {
		public long vertexFlags;

		public BSVertexDesc(ByteBuffer stream) throws IOException {
			vertexFlags = ByteConvert.readLong(stream);
		}

		/**
		 * only testing the mask="0xFFF00000000000" component of teh full 64bits
		 * @param flagBit
		 * @return
		 */
		public boolean isVertexAttributeSet(int flagBit) {
			return ((vertexFlags >> (flagBit << 11)) & 0x01) != 0;
		}

		//bits
		public static int	VF_Vertex			= 0;
		public static int	VF_UVs				= 1;
		public static int	VF_UVs_2			= 2;
		public static int	VF_Normals			= 3;
		public static int	VF_Tangents			= 4;
		public static int	VF_Vertex_Colors	= 5;
		public static int	VF_Skinned			= 6;
		public static int	VF_Land_Data		= 7;
		public static int	VF_Eye_Data			= 8;
		public static int	VF_Instance			= 9;
		public static int	VF_Full_Precision	= 10;
		public static int	VF_Unknown_1		= 11;
	}
	
	
	
}
