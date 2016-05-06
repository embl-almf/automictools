package unsorted;
//package testing;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.Locale;
import java.util.Scanner;
import java.io.BufferedWriter;
import java.io.IOException;
import java.text.DecimalFormat;


public class DataGrid {
	private static String DELIMS = "\t";	//string of delimiter characters
	private static DecimalFormat DECFORM=null; 
	public static void setDelims(String delims) {
		/**
		 * A static method to set delimiter characters (tab by default).
		 * These characters are used to separate values while reading from and
		 * writing into the file. 
		 * @arg	delims	a string with delimiter character(s)
		 */
		DELIMS = delims;
	}
	public static String getDelims() {
		/**
		 * A static method returning current delimeters string.
		 * @return	a string of delimeter characters.
		 */
		return DELIMS;
	}
	public static void setDecForm(DecimalFormat _df) {
		/**
		 * A static method to set to set output format for decimal numbers.
		 * used to set decimal separator
		 * @arg	_df	input format
		 */
		DECFORM = _df;
	}


	private double[][] grid;			//numerical grid matrix
	private String[] header;			//header strings array
	private int height;					//dimensions of the grid, excluding header
	private int width;					
	
	public DataGrid(int height, int width) {
		/**
		 * Zero-value constructor for DataGrid. Creates an instance of 
		 * DataGrid with given dimensions and fills numerical fields with default 
		 * (zero) values and header fields  with respective 'col 1', 
		 * 'col 2', etc. values
		 * 
		 * @param	height	height of the grid, excluding header string
		 * @param	width	width of the grid
		 * @throws 	may throw NegativeArraySize exception
		 */
		
		this.height = height;
		this.width = width;
		
		grid = new double[height][width];
		
		header = new String[width];
		for (int j=0; j<width; j++)
			header[j] = String.format("col %d", j+1);		
	}
	public DataGrid(File file) throws IOException {
		/**
		 * File reader constructor for DataGrid. Reads header strings and numerical
		 * values from CSV-style formatted file with values separated by delimeters DELIMS.
		 * Width is equal to number of header strings, height is equal to number of lines in
		 * the file minus one (excluding header). Rows with width other than number of headers
		 * will be cut out or extended with zeroes to fit this width.
		 * Very delicate and requires strict file formatting without trailing lines or
		 * characters. Any trailing lines will be counted as lines of zeroes.
		 * Meant to be used with File path constructor like this:
		 * <code>DataGrid myDataGrid = new DataGrid(new File("{path-to-file}"));</code>
		 * @arg	file	a file from where we'll be reading
		 * @throws	IOException if I/O error occurs when opening or reading, or if file specified is empty.
		 */
		
		//IOException may be thrown during attempt to open the scanner...
		Scanner s = new Scanner(new FileReader(file));
		s.useLocale(Locale.ENGLISH);
		//...but if the scanner opened sucessfully, it needs to be closed in case another 
		//IOException is thrown during reading, so we need try-finally block here
		try {
			//first, we count the lines in the file...
			int lineCount = 1;
			s.nextLine();//AH-count separately the first line
			while (s.hasNextDouble()/*.hasNextLine()*/) {//AH-first input from each line except first should be number
                lineCount++;
                s.nextLine();
            }
            //...so that we can initialize height
            height = lineCount-1;
            //then the scanner is reopened from the beggining of the file
            s = new Scanner(new FileReader(file));
            //actually, if there's no next line over here, the file is empty, 
            //and in that case IOException is forced-thrown
            if (s.hasNextLine())
            	header = s.nextLine().split(DELIMS);
            else 
            	throw new IOException();

            //width is initialized with number of header strings
            width = header.length;

            grid = new double[height][];
            for (int i=0; i<height; i++) {
            	String line = null;	//that's one-line buffer from the file
      
            	if (s.hasNextLine()) {
	            	line = s.nextLine();
            	}
            	else {			//an end-of-file check, just in case
            		s.close();
            		return;	
            	}
            	
            	//line is split by DELIMS into an array of strings with numbers
            	String[] splitter = line.split(DELIMS);
            	//this is where we choose whether to cut out the array or leave default zeros if it's to small
            	int size = Math.min(splitter.length, width);
            	//...and regardless of what our choice was, the grid width remains fixed
            	grid[i] = new double[width];

            	for (int j=0; j<size; j++) {
            		try {
            			grid[i][j] = Double.parseDouble(splitter[j]);	//convert strings into actual double values
            		}
            		catch (NumberFormatException e) {
            			System.err.println("Number format exception occured (trailing lines/characters?)\n");
            		}
            	}
            }
		}
		finally {
			s.close();
		}
	}
	
	public int getHeight() {
		/**
		 * Getter for grid height.
		 * @return	height of the grid, excluding header row.
		 */
		return height;
	}
	public int getWidth() {
		/**
		 * Getter for grid width.
		 * @return	width of the grid.
		 */
		return width;
	}
	public double getValue(int row, int col) {
		/**
		 * Simple value acquisition method. Note that row and column indexing starts 
		 * with 0 and that header is excluded from numeration.
		 * 
		 * @arg	row	number of row in the grid
		 * @arg	col	number of column in the grid
		 * @return	value located at (row,col) cell of the grid
		 * @throws	may throw IndexOutOfBoundsException if argument indexes are out of bounds
		 */	
		return grid[row][col];
	}
	public String getHeaderValue(int col) {
		/**
		 * Simple header string aquisition method. Note that indexing starts with 0;
		 * 
		 * @arg	col	number of column in the grid
		 * @return	string in header of column specified
		 * @throws	may throw IndexOutOfBoundsException if column number is out of bounds
		 */
		
		return header[col];
	}
	
	public void setValue(int row, int col, double value) {
		/**
		 * Simple value changing method. Note that row and column indexing starts 
		 * with 0 and that row 0 is the first row right after the header.
		 * 
		 * @arg	row		number of row in the grid
		 * @arg	col		number of column in the grid
		 * @arg	value	value to be assigned to location specified
		 * @throws		IndexOutOfBoundsException if argument indexes are out of bounds
		 */
		
		grid[row][col] = value;
	}
	public void setHeaderValue(int col, String value) {
		/**
		 * Simple header string changing method. Note that indexing starts with 0;
		 * 
		 * @arg	col		number of column in the grid
		 * @arg	value	string to be placed at specified column
		 * @throws		IndexOutOfBoundsException if column number is out of bounds
		 */
		
		header[col] = value;
	}
	public void setColumnValues(int col, double[] arr) {
		/**
		 * A method to replace specified column with specified array. If grid
		 * height and array size mismatch, additional or missing values from 
		 * array will be ignored (i.e. existing values in place of missing ones 
		 * will not be overwritten).
		 * @arg	col	number of column to replace
		 * @arg	arr	values to replace with
		 */
		
		int finisher = Math.min(height, arr.length);
		
		for (int i=0; i<finisher; i++)
			grid[i][col] = arr[i];		
	}
	public void writeToFile(File file) throws IOException {
		/**
		 * A write-to-file method using BufferedWriter. Meant to be used 
		 * with File path constructor like this:
		 * <code>myDataGrid.writeToFile(new File("{path-to-file}"));</code>
		 * Data is formatted in CSV style with values separated by 1st delimiter
		 * in DELIMS constant string.
		 * @arg	file	a file where we'll be writing
		 * @throws 		IOException if I/O error occurs when opening or writing.
		 */
		
		BufferedWriter writer = new BufferedWriter(new FileWriter(file));
		try {
			for (int i=0; i<width; i++) {
				writer.write(header[i]);
				if (i!=width-1)
					writer.write(DELIMS.charAt(0));
				else
					writer.newLine();
			}
			
			for (int i=0; i<height; i++) {
				for (int j=0; j<width; j++) {
					if (DECFORM==null)
						writer.write(Double.valueOf(grid[i][j]).toString());
					else
						writer.write(DECFORM.format(grid[i][j]));
					if (j!=width-1)
						writer.write(DELIMS.charAt(0));
				}
				writer.newLine();
			}
		}
		finally {
			writer.close();
		}
	}
	public void writeToConsole() {
		/**
		 * For debugging purposes.
		 */
		for (int j=0; j<width; j++)
			System.out.print(header[j] + "\t");
		System.out.println();
		for (int i=0; i<height; i++) {
			for (int j=0; j<width; j++){ 
				if (DECFORM==null)
					System.out.print(Double.valueOf(grid[i][j]).toString() + '\t');
				else
					System.out.print(DECFORM.format(grid[i][j]) + '\t');
			}
			System.out.println();
		}
	}
}
