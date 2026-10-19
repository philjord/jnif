package nif.niobject.hkx.reader;

/**
 * Contains information about a HKX File version and format.
 */
public class HeaderData {
	/**
	 * The version of the file, as an integer.
	 */
	public int version;

	/**
	 * The version name and identifier, contains additionnal information about the
	 * file's version.
	 */
	public String versionName;

	/**
	 * The padding after the header. Supported paddings are 0x00 (for most files)
	 * and 0x10 (for animation files).
	 */
	public long paddingAfter;
	
	
	public 	HeaderDescriptor descriptor = new HeaderDescriptor();

	/** 
	 * true mean 8 byte alignments
	 * false means 32bit and 4 byte alignments
	 * 
	 */
	public boolean is64bit; 

	/**
	 * 1 = little endian
	 * ? = big endian
	 */
	public byte endian;
	
	//TODO: I need the filename in here somehow to help debug
	@Override
	public String toString() {
		return "HKX Header: " + versionName;
	}
}
