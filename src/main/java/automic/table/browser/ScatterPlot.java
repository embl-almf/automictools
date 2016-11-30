package automic.table.browser;

import java.awt.BasicStroke;
import java.awt.Color;
//import java.awt.Point;
//import java.awt.geom.Point2D;
//import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.event.EventListenerList;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartMouseEvent;
import org.jfree.chart.ChartMouseListener;
import org.jfree.chart.ChartPanel;
//import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
//import org.jfree.chart.axis.ValueAxis;
import org.jfree.chart.entity.XYItemEntity;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.DomainInfo;
import org.jfree.data.Range;
import org.jfree.data.RangeInfo;
import org.jfree.data.xy.AbstractXYDataset;
import org.jfree.data.xy.XYDataset;
import org.jfree.ui.ApplicationFrame;

import automic.table.TableModel;

class DataSeries{
	
	List<Double> xList;
	List<Double> yList;
	List<Integer> indexList;

	public Double[] xArray;
	public Double[] yArray;
	public Integer[] indexArray;
	//String title;
	
	public DataSeries(/*String _title*/){
		/*title=_title;*/
		xList=new ArrayList<Double>();
		yList=new ArrayList<Double>();
		indexList=new ArrayList<Integer>();
	}
	
	public void addPoint(double _x, double _y, int _index){
		xList.add(_x);
		yList.add(_y);
		indexList.add(_index);
	}
	
	public void createArrays(){
		xArray=xList.toArray(new Double[xList.size()]);
		yArray=yList.toArray(new Double[yList.size()]);
		indexArray=indexList.toArray(new Integer[indexList.size()]);
	}
}

@SuppressWarnings("serial")
class ScatterPlotDataset extends AbstractXYDataset implements XYDataset, DomainInfo, RangeInfo{
	
	private static final String DEFAULT_SERIES_TAG="All";
	
	int seriesCount;
	DataSeries[] seriesArray;
	String[] seriesTitles;
	
    /** The minimum domain value. */
    private Number domainMin;

    /** The maximum domain value. */
    private Number domainMax;

    /** The minimum range value. */
    private Number rangeMin;

    /** The maximum range value. */
    private Number rangeMax;

    /** The range of the domain. */
    private Range domainRange;

    /** The range. */
    private Range range;

    public ScatterPlotDataset(TableModel _table, String _xTag, String _yTag, String _factorTag, String _showTag)throws Exception{
    	
    	int nRows=_table.getRowCount();
    	double[] allXValues=_table.getNumericColumn(_xTag);
    	double[] allYValues=_table.getNumericColumn(_yTag);
    	String[] factorValues=(_factorTag==null)?null:_table.getFactorArray(_factorTag);
    	boolean[] showValues=(_showTag==null)?null:_table.getBooleanArray(_showTag);
    	
    	seriesTitles=(_factorTag==null)?new String[]{DEFAULT_SERIES_TAG}:_table.getUniqueFactorValues(_factorTag);
    	seriesCount=seriesTitles.length;
    	
    	seriesArray=new DataSeries[seriesCount];
    	for (int seriesIndex=0;seriesIndex<seriesCount;seriesIndex++)
    		seriesArray[seriesIndex]=new DataSeries();
    	
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
    	
    	for (int dataIndex=0; dataIndex<nRows; dataIndex++){
    		if(_showTag!=null)
    			if(!showValues[dataIndex])
    				continue;
    		Double x=allXValues[dataIndex];
    		Double y=allYValues[dataIndex];
    		int seriesIndex=(_factorTag==null)?0:getSeriesIndex(factorValues[dataIndex]);
    		seriesArray[seriesIndex].addPoint(x, y, dataIndex);
    		
    		if(x<minX)  minX = x;
    		if(x>maxX)  maxX = x;	
    		if(y<minY)  minY = y;
    		if(y>maxY)  maxY = y;	

    	}
        this.domainMin = new Double(minX);
        this.domainMax = new Double(maxX);
        this.domainRange = new Range(minX, maxX);

        this.rangeMin = new Double(minY);
        this.rangeMax = new Double(maxY);
        this.range = new Range(minY, maxY);

    	
       	for (int seriesIndex=0;seriesIndex<seriesCount;seriesIndex++)
       		seriesArray[seriesIndex].createArrays();
    	
    	
    }
    
    private int getSeriesIndex(String _seriesTitle){
    	for(int i =0;i<seriesCount;i++)
    		if(_seriesTitle.equals(seriesTitles[i]))
    			return i;
    		
    	return -1;
    }
	
    @Override
    public Number getX(int series, int item) {
        return seriesArray[series].xArray[item];
    }
    
    @Override
    public Number getY(int series, int item) {
        return seriesArray[series].yArray[item];
    }

    public int getDataIndex(int series, int item) {
        return seriesArray[series].indexArray[item];
    }

    
    @Override
    public int getSeriesCount() {
        return seriesCount;
    }
    
    @Override
    public Comparable getSeriesKey(int series) {
        return seriesTitles[series];
    }
    
    @Override
    public int getItemCount(int series) {
        return seriesArray[series].xArray.length;
    }

    /**
     * Returns the minimum domain value.
     *
     * @return The minimum domain value.
     */
    public double getDomainLowerBound() {
        return this.domainMin.doubleValue();
    }

    /**
     * Returns the lower bound for the domain.
     * 
     * @param includeInterval  include the x-interval?
     * 
     * @return The lower bound.
     */
    @Override
    public double getDomainLowerBound(boolean includeInterval) {
        return this.domainMin.doubleValue();
    }
    
    /**
     * Returns the maximum domain value.
     *
     * @return The maximum domain value.
     */
    public double getDomainUpperBound() {
        return this.domainMax.doubleValue();
    }

    /**
     * Returns the upper bound for the domain.
     * 
     * @param includeInterval  include the x-interval?
     * 
     * @return The upper bound.
     */
    @Override
    public double getDomainUpperBound(boolean includeInterval) {
        return this.domainMax.doubleValue();
    }
    
    /**
     * Returns the range of values in the domain.
     *
     * @return the range.
     */
    public Range getDomainBounds() {
        return this.domainRange;
    }

    /**
     * Returns the bounds for the domain.
     * 
     * @param includeInterval  include the x-interval?
     * 
     * @return The bounds.
     */
    @Override
    public Range getDomainBounds(boolean includeInterval) {
        return this.domainRange;
    }
    
    /**
     * Returns the range of values in the domain.
     *
     * @return the range.
     */
    public Range getDomainRange() {
        return this.domainRange;
    }

    /**
     * Returns the minimum range value.
     *
     * @return The minimum range value.
     */
    public double getRangeLowerBound() {
        return this.rangeMin.doubleValue();
    }
    
    /**
     * Returns the lower bound for the range.
     * 
     * @param includeInterval  include the y-interval?
     * 
     * @return The lower bound.
     */
    @Override
    public double getRangeLowerBound(boolean includeInterval) {
        return this.rangeMin.doubleValue();
    }

    /**
     * Returns the maximum range value.
     *
     * @return The maximum range value.
     */
    public double getRangeUpperBound() {
        return this.rangeMax.doubleValue();
    }

    /**
     * Returns the upper bound for the range.
     * 
     * @param includeInterval  include the y-interval?
     * 
     * @return The upper bound.
     */
    @Override
    public double getRangeUpperBound(boolean includeInterval) {
        return this.rangeMax.doubleValue();
    }
    
    /**
     * Returns the range of values in the range (y-values).
     *
     * @param includeInterval  include the y-interval?
     * 
     * @return The range.
     */
    @Override
    public Range getRangeBounds(boolean includeInterval) {
        return this.range;
    }
    
    /**
     * Returns the range of y-values.
     * 
     * @return The range.
     */
    public Range getValueRange() {
        return this.range;
    }
    
    /**
     * Returns the minimum domain value.
     * 
     * @return The minimum domain value.
     */
    public Number getMinimumDomainValue() {
        return this.domainMin;
    }
    
    /**
     * Returns the maximum domain value.
     * 
     * @return The maximum domain value.
     */
    public Number getMaximumDomainValue() {
        return this.domainMax;
    }
    
    /**
     * Returns the minimum range value.
     * 
     * @return The minimum range value.
     */
    public Number getMinimumRangeValue() {
        return this.domainMin;
    }
    
    /**
     * Returns the maximum range value.
     * 
     * @return The maximum range value.
     */
    public Number getMaximumRangeValue() {
        return this.domainMax;
    }

	
}

@SuppressWarnings("serial")
public class ScatterPlot extends ApplicationFrame {


    class MyChartMouseListener implements ChartMouseListener {

        ChartPanel panel;

        /**
         * Creates a new mouse listener.
         *
         * @param panel  the panel.
         */
        public MyChartMouseListener(ChartPanel panel) {
            this.panel = panel;
        }
        /**
         * Callback method for receiving notification of a mouse click on a
         * chart.
         *
         * @param event  information about the event.
         */
        public void chartMouseClicked(ChartMouseEvent event) {
            
        	try{
        		XYItemEntity xyitem=(XYItemEntity) event.getEntity(); // get clicked entity
        		//XYDataset dataset = (XYDataset)xyitem.getDataset(); // get data set
        		int itemIndex=xyitem.getItem();
        		int seriesIndex=xyitem.getSeriesIndex();
        		int dataIndex=dataset.getDataIndex(seriesIndex,itemIndex);
        		//System.out.println("DataIndex= "+dataIndex);
        		//System.out.println("X value= "+dataset.getXValue(xyitem.getSeriesIndex(), xyitem.getItem()));
        		//System.out.println("Y value= "+dataset.getYValue(xyitem.getSeriesIndex(), xyitem.getItem()));
        		fireSelectDatasetEvent(dataIndex);
        		//Comparable comparable=dataset.getSeriesKey(0);
        		//XYPlot xyplot = (XYPlot) event.getChart().getPlot();
        		//System.out.println(xyplot.getRangeCrosshairValue());
        	}catch(Exception _ex){
        		//message to logger should be here
        	}
        	
        	
//        	int x = event.getTrigger().getX();
//            int y = event.getTrigger().getY();
//
//            // the following translation takes account of the fact that the
//            // chart image may have been scaled up or down to fit the panel...
//            Point2D p = this.panel.translateScreenToJava2D(new Point(x, y));
//
//            // now convert the Java2D coordinate to axis coordinates...
//            XYPlot plot = (XYPlot) this.panel.getChart().getPlot();
//            ChartRenderingInfo info = this.panel.getChartRenderingInfo();
//            Rectangle2D dataArea = info.getPlotInfo().getDataArea();
//            double xx = plot.getDomainAxis().java2DToValue(p.getX(), dataArea,
//                    plot.getDomainAxisEdge());
//            double yy = plot.getRangeAxis().java2DToValue(p.getY(), dataArea,
//                    plot.getRangeAxisEdge());
//
//            // just for fun, lets convert the axis coordinates back to component
//            // coordinates...
//            ValueAxis domainAxis = plot.getDomainAxis();
//            ValueAxis rangeAxis = plot.getRangeAxis();
//            double xxx = domainAxis.valueToJava2D(xx, dataArea,
//                    plot.getDomainAxisEdge());
//            double yyy = rangeAxis.valueToJava2D(yy, dataArea,
//                    plot.getRangeAxisEdge());
//
//            Point2D p2 = this.panel.translateJava2DToScreen(
//                    new Point2D.Double(xxx, yyy));
//            System.out.println("Mouse coordinates are (" + x + ", " + y
//                + "), in data space = (" + xx + ", " + yy + ").");
//            System.out.println("--> (" + p2.getX() + ", " + p2.getY() + ")");
        }

        /**
         * Callback method for receiving notification of a mouse movement on a
         * chart.
         *
         * @param event  information about the event.
         */
        public void chartMouseMoved(ChartMouseEvent event) {
            // ignore
        }

    }
    
    protected EventListenerList listenerList = new EventListenerList();
    
	public void addDatasetEventListener(DatasetEventListener listener) {
		listenerList.add(DatasetEventListener.class, listener);
	}
	
	private void fireSelectDatasetEvent(int _datasetIndex) {
		Object[] listeners = listenerList.getListenerList();
		for (int i = 0; i < listeners.length; i = i+2) {
			if (listeners[i] == DatasetEventListener.class) {
				((DatasetEventListener) listeners[i+1]).selectDatasetEventTriggered(new DatasetEvent(this, _datasetIndex));
		    }
		}
	}

	
	
	
    ScatterPlotDataset dataset;
	
	//ScatterPlotDataset dataset;
	//String xTitle;
	//String yTitle;
	
	public ScatterPlot(TableModel _table, String _xTag, String _yTag, String _factorTag, String _showTag)throws Exception{
		super(_yTag+" vs "+ _xTag);
		
		//xTitle=_xTag;
		//yTitle=_yTag;
		dataset=new ScatterPlotDataset(_table,_xTag, _yTag, _factorTag, _showTag);
		JPanel chartPanel = createPanel(_xTag, _yTag);
		chartPanel.setPreferredSize(new java.awt.Dimension(500, 270));
		setContentPane(chartPanel);
	}
	
	private JPanel createPanel(String _xTitle, String _yTitle){
		JFreeChart chart = createChart( _xTitle, _yTitle);
        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setMouseWheelEnabled(true);
        chartPanel.addChartMouseListener(new MyChartMouseListener(chartPanel));
        return chartPanel;
	}

	private JFreeChart createChart(String _xTitle, String _yTitle) {
	    JFreeChart chart = ChartFactory.createScatterPlot(_yTitle+" vs "+ _xTitle,
	            _xTitle, _yTitle, dataset, PlotOrientation.VERTICAL, true, true, false);

	    XYPlot plot = (XYPlot) chart.getPlot();
	    plot.setNoDataMessage("NO DATA");
	    
	    plot.setDomainCrosshairVisible(true);
        plot.setDomainCrosshairLockedOnData(true);
        plot.setRangeCrosshairVisible(true);
        plot.setRangeCrosshairLockedOnData(true);

	    plot.setDomainPannable(true);
	    plot.setRangePannable(true);
	    plot.setDomainZeroBaselineVisible(true);
	    plot.setRangeZeroBaselineVisible(true);

	    plot.setDomainGridlineStroke(new BasicStroke(0.0f));
	    plot.setDomainMinorGridlineStroke(new BasicStroke(0.0f));
	    plot.setDomainGridlinePaint(Color.blue);
	    plot.setRangeGridlineStroke(new BasicStroke(0.0f));
	    plot.setRangeMinorGridlineStroke(new BasicStroke(0.0f));
	    plot.setRangeGridlinePaint(Color.blue);

	    plot.setDomainMinorGridlinesVisible(true);
	    plot.setRangeMinorGridlinesVisible(true);

	    XYLineAndShapeRenderer renderer
	            = (XYLineAndShapeRenderer) plot.getRenderer();
	    renderer.setSeriesOutlinePaint(0, Color.black);
	    renderer.setUseOutlinePaint(true);
	    NumberAxis domainAxis = (NumberAxis) plot.getDomainAxis();
	    domainAxis.setAutoRangeIncludesZero(false);

	    domainAxis.setTickMarkInsideLength(2.0f);
	    domainAxis.setTickMarkOutsideLength(2.0f);

	    domainAxis.setMinorTickCount(2);
	    domainAxis.setMinorTickMarksVisible(true);

	    NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
	    rangeAxis.setTickMarkInsideLength(2.0f);
	    rangeAxis.setTickMarkOutsideLength(2.0f);
	    rangeAxis.setMinorTickCount(2);
	    rangeAxis.setMinorTickMarksVisible(true);
	    
	    return chart;
	}
}
