package org.cytoscape.legend;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.cytoscape.service.util.CyServiceRegistrar;
import org.cytoscape.view.model.CyNetworkView;
import org.cytoscape.view.model.VisualProperty;
import org.cytoscape.view.presentation.annotations.AnnotationFactory;
import org.cytoscape.view.presentation.annotations.AnnotationManager;
import org.cytoscape.view.presentation.annotations.GroupAnnotation;
import org.cytoscape.view.presentation.annotations.ShapeAnnotation;
import org.cytoscape.view.presentation.annotations.ShapeAnnotation.ShapeType;
import org.cytoscape.view.presentation.annotations.TextAnnotation;
import org.cytoscape.view.presentation.property.values.LineType;
import org.cytoscape.view.vizmap.mappings.BoundaryRangeValues;
import org.cytoscape.view.vizmap.mappings.ContinuousMapping;
import org.cytoscape.view.vizmap.mappings.ContinuousMappingPoint;

public class LegendFactory {

	private AnnotationFactory<ShapeAnnotation> shapeFactory;
	private AnnotationFactory<TextAnnotation> textFactory;
	private AnnotationFactory<GroupAnnotation> groupFactory;
//	private AnnotationFactory<ArrowAnnotation> arrowFactory;
	private AnnotationManager annotationMgr;
	private CyServiceRegistrar registrar;
	private FontRenderContext fontRenderContext;
//	private CyNetworkView networkView;
	private LegendController controller;
	
	boolean verbose = false;
		
	public LegendFactory(CyServiceRegistrar reg, LegendController ctrol)		//, CyNetworkView view
	{
		registrar = reg;
//		networkView = view;
		controller = ctrol;
		annotationMgr = registrar.getService(AnnotationManager.class);
		if (annotationMgr == null) 
			System.err.println("AnnotationManager is null");
		shapeFactory =  (AnnotationFactory<ShapeAnnotation>)registrar.getService( AnnotationFactory.class,"(type=ShapeAnnotation.class)");
		if (shapeFactory == null) 
			System.err.println("shapeFactory is null");
//		arrowFactory =  (AnnotationFactory<ArrowAnnotation>)registrar.getService( AnnotationFactory.class,"(type=ArrowAnnotation.class)");
//		if (arrowFactory == null) 
//			System.err.println("arrowFactory is null");
		textFactory =  (AnnotationFactory<TextAnnotation>)registrar.getService( AnnotationFactory.class,"(type=TextAnnotation.class)");
		if (textFactory == null) 
			System.err.println("textFactory is null");
		groupFactory =  (AnnotationFactory<GroupAnnotation>)registrar.getService( AnnotationFactory.class,"(type=GroupAnnotation.class)");
		if (groupFactory == null) 
			System.err.println("groupFactory is null");
		fontRenderContext = new FontRenderContext(new AffineTransform(),true,true);     
		
	}
	boolean borderBox = false;
	public void setDrawBorder(boolean show)	{ borderBox = show;	}
	int RIGHT_MARGIN = 0;
	public int getRightMargin() {		return RIGHT_MARGIN;		}

	public boolean addContinuousMapLegend(ContinuousMapping<?, ?> continFn, int X, int Y, Dimension ioSize, String shapeName) {
		
		int width = ioSize.width ;
		int height = ioSize.height;
		Object v = null;
		VisualProperty<?> prop = continFn.getVisualProperty();
		String dispName = prop.getDisplayName();
		BoundaryRangeValues<Double> range = getFunctionRange(continFn);
		BoundaryRangeValues<Double> rangeY = getFunctionRangeY(continFn);
		double minimum = range.lesserValue;
		double maximum = range.greaterValue;
//		double minimumY = range.lesserValue;
//		double maximumY = range.greaterValue;
		v = prop.getDefault();
		String title = dispName + ":  " + continFn.getMappingColumnName();
		if (verbose)
		{
			System.out.print(title + " has range (" + minimum + "  - " + maximum + ") "); 					
			System.out.print(" has Y range (" + rangeY.lesserValue + "  - " + rangeY.greaterValue + ") "); 					
			System.out.println(" and is of type " + getType(v)); 					
			System.out.println("Draw box: " + (borderBox ? "true" : "false")); 	
		}
		
		RIGHT_MARGIN = 0;
		GroupAnnotation legend = null;
		if (v instanceof Color)
			legend = addGradientLegend(title, X, Y, width, height, continFn);
		else if (isFontSize(v))
			legend = addFontSizeLegend(title, X, Y, ioSize, minimum, maximum, Color.LIGHT_GRAY);
		else if ("Node Size".contentEquals(dispName))
			legend = addNodeSizeLegend(title, X, Y, new Dimension(width, height), continFn, Color.LIGHT_GRAY, shapeName);
		else if (isNumeric(v))
			legend = addRampLegend(title, X, Y, width, height, continFn, Color.LIGHT_GRAY);
		ioSize.width += RIGHT_MARGIN;
		
		if (legend != null)
			annotationMgr.addAnnotation(legend);
		return legend != null;
	}
	

	private BoundaryRangeValues<Double> getFunctionRange(ContinuousMapping<?, ?> continFn)
	{
		Object pts = continFn.getAllPoints();
		List<ContinuousMappingPoint<?, ?>> list = (List<ContinuousMappingPoint<?, ?>>) pts;
		double minimum = Double.MAX_VALUE;
		double maximum = -Double.MAX_VALUE;
		for (ContinuousMappingPoint<?, ?> pt : list)
		{
			Double v = (Double) pt.getValue();
//			BoundaryRangeValues range = pt.getRange();
//			System.out.println(String.format("value:  %3.1f", v));
//			System.out.println("range: " + range.equalValue);
			if (v instanceof Double)
			{
				minimum = Math.min(minimum, (Double) v);
				maximum = Math.max(maximum, (Double) v);
			}
		}
		BoundaryRangeValues<Double> range = new BoundaryRangeValues<Double>(minimum,maximum,maximum);
		return range;
		
	}
	private BoundaryRangeValues<Double> getFunctionRangeY(ContinuousMapping<?, ?> continFn)
	{
		Object pts = continFn.getAllPoints();
		List<ContinuousMappingPoint<?, ?>> list = (List<ContinuousMappingPoint<?, ?>>) pts;
		double minimumY = Double.MAX_VALUE;
		double maximumY = -Double.MAX_VALUE;
		for (ContinuousMappingPoint<?, ?> pt : list)
		{
			Double v = (Double) pt.getValue();
			BoundaryRangeValues<?> range = pt.getRange();
//			System.out.println(String.format("range:  %3.1f", v));
//			System.out.println("range: " + range.equalValue);
			if (range.equalValue instanceof Double)
			{
				minimumY = Math.min(minimumY, (Double) range.equalValue);
				maximumY = Math.max(maximumY, (Double) range.equalValue);
			}
			if (range.equalValue instanceof Integer)
			{
				minimumY = Math.min(minimumY, (Integer) range.equalValue);
				maximumY = Math.max(maximumY, (Integer) range.equalValue);
			}
			if (range.equalValue instanceof Color)		// TODO
			{
				minimumY = Math.min(minimumY, ((Color) range.equalValue).getRGB());
				maximumY = Math.max(maximumY, ((Color) range.equalValue).getRGB());
			}
		}
		BoundaryRangeValues<Double> range = new BoundaryRangeValues<Double>(minimumY,maximumY,maximumY);
		return range;
		
	}


	private List<Point2D> getPoints(ContinuousMapping<?, ?> continFn)
	{
		Object pts = continFn.getAllPoints();
		List<ContinuousMappingPoint<?, ?>> list = (List<ContinuousMappingPoint<?, ?>>) pts;
		List<Point2D> pointlist = new ArrayList<Point2D>();
//		double minimumY = Double.MAX_VALUE;
//		double maximumY = Double.MIN_VALUE;
		for (ContinuousMappingPoint<?, ?> pt : list)
		{
			Double v = (Double) pt.getValue();
			BoundaryRangeValues<?> range = pt.getRange();
			Double y = 0.;
			if (range.equalValue instanceof Integer)
				y = 0.0 + (Integer) range.equalValue;
			else if (range.equalValue instanceof Double)
				y = (Double) range.equalValue;
			
//			System.out.println("( " + v + ", " + range.equalValue);
			Point2D coords = new Point2D.Double(v,y);
			pointlist.add(coords);

		}
		return pointlist;
		
	}

	/*
	 *  Find the value that the mapping gives for x.  The points are in the order of x.
	 */
	private static double interpolate(List<Point2D> pts, double x)
	{
		Point2D prev = pts.get(0);
		for (Point2D pt : pts)
		{
			if (x <= pt.getX())
			{
				double dx = pt.getX() - prev.getX();
				if (dx == 0) return pt.getY();
				return prev.getY() + (x - prev.getX()) / dx * (pt.getY() - prev.getY());
			}
			prev = pt;
		}
		return prev.getY();
	}

	/*
	 *  Format a label, with more decimals if the range is small (e.g. p-values)
	 */
	private static String formatValue(double val, double range, int minDecimals)
	{
		int decimals = minDecimals;
		if (range > 0)
			decimals = Math.max(minDecimals, 1 - (int) Math.floor(Math.log10(range)));
		return String.format("%." + decimals + "f", val);
	}

	
	//----------- Legend Subtypes ----------------------------------------
	//------------------------------------------------------------------
	public GroupAnnotation addDiscreteColorLegend(String title, int x, int y, Dimension ioSize, Color[] colors, String[] names)
	{
		boolean orientVertically = true;
	int NCELLS = colors.length;
	float MARGIN = 10;
	float LINE_HEIGHT = 25;
	float SWATCH_HEIGHT = LINE_HEIGHT + MARGIN;;
	float CELL_HEIGHT = SWATCH_HEIGHT + MARGIN;
	float SWATCH_WIDTH = 80;
	float CELL_WIDTH = SWATCH_WIDTH + MARGIN;
	Font labelFont = getLabelFont();  
	int maxLabelWidth = getMaxLabelWidth(names, labelFont);
	int labelHeight = getStringHeight(names[0], labelFont);
	int HALF_DIF = (int)((LINE_HEIGHT + labelHeight) / 2.5);
	
	float width =  3 * MARGIN + (orientVertically ? (CELL_WIDTH + maxLabelWidth) : (CELL_WIDTH * NCELLS));
	float height = 2 * MARGIN +  (orientVertically ? (CELL_HEIGHT * NCELLS) : (MARGIN + CELL_HEIGHT));
	ioSize.setSize(width, height);

	// Construct the annotations to add to the diagram

		int NLINES = colors.length;

		CyNetworkView networkView = controller.getNetworkView();
		GroupAnnotation group = createGroupWithHeader(title, x, y, (int) width, (int) height);
		if (group == null) return null;
		addBorderBox(group, x, y, (int) width, (int) height);
		for (int i=0; i < NLINES; i++)
		{
			float xx = MARGIN + (orientVertically ?  0 : (i * CELL_WIDTH));
			float yy = MARGIN + (orientVertically ?  (i * CELL_HEIGHT) : 0);
			Object[] swatchArgs = { "x", x + xx, "y", y + yy , "width", SWATCH_WIDTH, "height", SWATCH_HEIGHT,  "shapeType" , "Rectangle"};
			Map<String,String> strs = ezMap(swatchArgs);
			ShapeAnnotation lineBox = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, strs);
			lineBox.setFillColor(colors[i]);
			lineBox.setCanvas("background");
			group.addMember(lineBox);

			float dx = xx + (orientVertically ? CELL_WIDTH + MARGIN :  MARGIN);
			float dy = yy + (orientVertically ? CELL_HEIGHT /2f : CELL_HEIGHT);
			Object[] textArgs = { "x", x + dx , "y", y + dy - HALF_DIF, "width", width - xx, "height", LINE_HEIGHT, "text", names[i]};
			strs = ezMap(textArgs);
			strs.put("fontFamily", labelFont.getFontName());
			strs.put("fontStyle", "" + labelFont.getStyle());
			strs.put("fontSize", "" + labelFont.getSize());
			TextAnnotation textBox = textFactory.createAnnotation(TextAnnotation.class, networkView, strs);
			textBox.setCanvas("background");
			group.addMember(textBox);
		}
		annotationMgr.addAnnotation(group);
		
		return group;
	}
	//------------------------------------------------------------------
	
	int getMaxLabelWidth(String[] labels, Font font)
	{
		int maxLabelWidth = 0;
		for (int i=0; i < labels.length; i++)
		{
			int w =  getStringWidth(labels[i], font);
			maxLabelWidth = Math.max(maxLabelWidth, w);
		}
		return maxLabelWidth;
		
		
	}
	int getLabelHeight(String text, Font font)
	{
		return getStringHeight(text, font);
	}

	//------------------------------------------------------------------
	// discrete
	public GroupAnnotation addShapeLegend(String title, int x, int y, Dimension ioSize, ShapeType[] shapes, String[] names)
	{
		int MARGIN = 10;			
		int NCELLS = shapes.length;
		int CELL_HEIGHT = 80;
		int CELL_WIDTH = 80;
		int LABEL_HEIGHT = 30;
		
		if (NCELLS == 0) return null;
		Font labelFont = getLabelFont();  
		int maxLabelWidth = getMaxLabelWidth(names, labelFont);
		int labelHeight = getStringHeight(names[0], labelFont);
		int HALF_DIF = (int)((CELL_HEIGHT - labelHeight) / 2);
		
		boolean orientVertically = true;
		int width =  3 * MARGIN + (orientVertically ? (CELL_WIDTH + maxLabelWidth) : (CELL_WIDTH * NCELLS));
		int height = 2 * MARGIN +  (orientVertically ? (CELL_HEIGHT * NCELLS) : (CELL_HEIGHT + LABEL_HEIGHT));
		ioSize.setSize(width, height);

		CyNetworkView networkView = controller.getNetworkView();

		GroupAnnotation group = createGroupWithHeader(title, x, y, width, height + MARGIN);
		if (group == null) return null;
		addBorderBox(group, x, y, (int) width, (int) height + MARGIN);
		
		for (int i=0; i < NCELLS; i++)
		{
			float xx = MARGIN + (orientVertically ? 0 : (i * CELL_HEIGHT));
			float yy = MARGIN + (orientVertically ? (i * CELL_HEIGHT) + 20 : 0);
			float siz = CELL_HEIGHT - MARGIN;
			Object[] shapeArgs = { "x", x + xx, "y", y + yy , "width", siz, "height", siz,  "shapeType" , shapes[i].name() };
			Map<String,String> strs = ezMap(shapeArgs);
			ShapeAnnotation shape = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, strs);
			shape.setFillColor(Color.lightGray);
			shape.setCanvas("background");
//			annotationMgr.addAnnotation(lineBox);
			group.addMember(shape);

			int halfStringWidth = maxLabelWidth / 2;
			float HALF_CELL_HEIGHT = CELL_HEIGHT / 2.0f;
			float dx = xx + (orientVertically ? (MARGIN + CELL_HEIGHT) : HALF_CELL_HEIGHT-halfStringWidth);
			float dy = yy + (orientVertically ? HALF_CELL_HEIGHT  : CELL_HEIGHT);
			Object[] textArgs = { "x", x + dx, "y", y + dy - HALF_DIF, "width", 200, "height", CELL_HEIGHT, "text", names[i]};
			strs = ezMap(textArgs);
			strs.put("fontFamily", labelFont.getFontName());
			strs.put("fontStyle", "" + labelFont.getStyle());
			strs.put("fontSize", "" + labelFont.getSize()
			);
			TextAnnotation textBox = textFactory.createAnnotation(TextAnnotation.class, networkView, strs);
			group.addMember(textBox);
		}
		return group;
	}
	
	
	
	private Font getLabelFont() {
		return new Font(Font.SANS_SERIF, 0, 20);
	}
//	//------------------------------------------------------------------
//	// discrete
//	public GroupAnnotation addLinetypeLegend(String title, int x, int y, Dimension ioSize, LineType[] strokes, String[] names)
//	{
//		//TODO
//		int NCELLS = strokes.length;
//		int MARGIN = 10;
//		int LINE_HEIGHT = 25;
//		int SWATCH_HEIGHT = LINE_HEIGHT + MARGIN;
//		int CELL_HEIGHT = SWATCH_HEIGHT + MARGIN;
//		int SWATCH_WIDTH = 120;
//		int CELL_WIDTH = SWATCH_WIDTH + MARGIN;
//		int LABEL_HEIGHT = LINE_HEIGHT + MARGIN;
//
//		boolean orientVertically = true;
//		Font font = getLabelFont();
//		int maxLabelWidth = getMaxLabelWidth(names, font);
//		int labelHeight = getStringHeight(names[0], font);
//		int half_dif = (CELL_HEIGHT - labelHeight) / 2;
//		int width =  3 * MARGIN + (orientVertically ? (CELL_WIDTH + maxLabelWidth) : (CELL_WIDTH * NCELLS));
//		int height = 2 * MARGIN +  (orientVertically ? (CELL_HEIGHT * NCELLS) : (CELL_HEIGHT + LABEL_HEIGHT));
//		ioSize.setSize(width, height);
//	
//		GroupAnnotation group = createGroupWithHeader(title, x, y, width, height);
//		if (group == null) return null;
//		addBorderBox(group, x, y,  width, height);
//		
//		
//		for (int i = 0; i < strokes.length; i++)			//LineType type : strokes
//		{
//			float xx = MARGIN + (orientVertically ? MARGIN : (i * CELL_WIDTH));
//			float yy = MARGIN + (orientVertically ? (i * CELL_HEIGHT) + 20 : 0);
//			Object[] srcArgs = { "x", x + xx, "y", y + yy,  "width", "2",  "height", "2","shapeType", "Ellipse","fillColor", 0 };
//			ShapeAnnotation src = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, ezMap(srcArgs));
////			src.moveAnnotation(new Point2D.Double(x + xx,y + yy));
//			
//			src.setCanvas("background");
//			group.addMember(src);
////			annotationMgr.addAnnotation(src);
//			
//			Object[] targArgs = { "x", x + xx + SWATCH_WIDTH, "y", y + yy ,  "width", 2,  "height", 2,"shapeType", "Rectangle","fillColor", 0 };
//			ShapeAnnotation targ = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, ezMap(targArgs));
//			targ.setCanvas("background");
//			group.addMember(targ);
////			annotationMgr.addAnnotation(targ);
//
//			float dx = xx + (orientVertically ? CELL_WIDTH : 0);
//			float dy = yy + (orientVertically ? 0  : CELL_HEIGHT);
//			Object[] textArgs = { "x", x + dx, "y", y + dy - half_dif,  "width", 40,  "height", 20, "fontSize", font.getSize(), "fontFamily", font.getFamily() };
//			
//			TextAnnotation text = textFactory.createAnnotation(TextAnnotation.class, networkView, ezMap(textArgs));
//			text.setCanvas("background");
//			text.setText(names[i]);
//			group.addMember(text);
////			annotationMgr.addAnnotation(text);
//
//			Object[] arrowArgs = { "x", x + xx, "y", y + yy, "lineThickness", "8" };   //, "edgeLineStyle", type.getSerializableString()    "width", 40,  "height", 8, "edgeLineStyle", "Dash Dot"
//			Map<String, String> argv = ezMap(arrowArgs);
//			ArrowAnnotation arrow = arrowFactory.createAnnotation(ArrowAnnotation.class, networkView, argv);  //
//			arrow.setSource(src);
//			arrow.setTarget(targ);
//			arrow.setLineWidth(8);
//			arrow.setLineColor(Color.BLACK);		//discreteColors[i]
//			arrow.setAnchorType(ArrowEnd.SOURCE, AnchorType.CENTER);
////			arrow.setAnchorType(ArrowEnd.TARGET, AnchorType.CENTER);
//			arrow.moveAnnotation(new Point2D.Double(x + xx,y + yy));
//			arrow.setCanvas("foreground");
//			group.addMember(arrow);
////			annotationMgr.addAnnotation(arrow);
//		}
//		return group;
//	}
//	Color[] discreteColors = { Color.BLACK, Color.BLUE, Color.RED, Color.GREEN, Color.CYAN, Color.GRAY, Color.MAGENTA, Color.YELLOW };
//	//------------------------------------------------------------------
//	// discrete
//	public GroupAnnotation addArrowheadLegend(String title, int x, int y, Dimension ioSize, String[] arrows, String[] names)
//	{
//		//TODO
//		int NCELLS = arrows.length;
//		int MARGIN = 10;
//		int LINE_HEIGHT = 25;
//		int SWATCH_HEIGHT = LINE_HEIGHT + MARGIN;;
//		int CELL_HEIGHT = SWATCH_HEIGHT + MARGIN;
//		int SWATCH_WIDTH = 120;
//		int CELL_WIDTH = SWATCH_WIDTH + MARGIN;
//		int LABEL_HEIGHT = LINE_HEIGHT + MARGIN;
//		Font font = getLabelFont();
//		int maxLabelWidth = getMaxLabelWidth(names, font);
//		int labelHeight = getStringHeight(names[0], font);
//		int half_dif = (CELL_HEIGHT - labelHeight) / 2;
//
//		boolean orientVertically = true;
//		int width =  3 * MARGIN + (orientVertically ? (CELL_WIDTH + maxLabelWidth) : (CELL_WIDTH * NCELLS));
//		int height = 2 * MARGIN +  (orientVertically ? (CELL_HEIGHT * NCELLS) : (CELL_HEIGHT + LABEL_HEIGHT));
//		ioSize.setSize(width, height);
//		GroupAnnotation group = createGroupWithHeader(title, x, y, width, height);
//		if (group == null) return null;
//		addBorderBox(group, x, y, width, height);
//		
//		for (int i = 0; i < arrows.length; i++)
//		{
//			float xx = MARGIN + (orientVertically ? 0 : (i * CELL_WIDTH));
//			float yy = MARGIN + (orientVertically ? (i * CELL_HEIGHT) + 20 : 0);
//			String type = arrows[i];
//			String name = names[i];
//			
//			Object[] dotArgs = { "x", x + xx, "y", y + yy,  "width", 2,  "height", 2, "shapeType", "Ellipse","fillColor", "0" };
//			ShapeAnnotation src = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, ezMap(dotArgs));
//			group.addMember(src);
//			
//			Object[] targArgs = { "x", x + xx + SWATCH_WIDTH, "y",  y + yy,  "width", 2,  "height", 2,"shapeType", "Rectangle","fillColor", 0 };
//			ShapeAnnotation targ = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, ezMap(targArgs));
//			group.addMember(targ);
//
//			float dx = xx + (orientVertically ? CELL_WIDTH : 0);
//			float dy = yy + (orientVertically ? 0  : CELL_HEIGHT);
//			Object[] textArgs = { "x", x + dx , "y", y + dy - half_dif,  "width", 40,  "height", 20, "fontSize","" + font.getSize() , "fontFamily", font.getFamily() };
//			TextAnnotation text = textFactory.createAnnotation(TextAnnotation.class, networkView, ezMap(textArgs));
//			text.setText(name);
//			group.addMember(text);
//
//			boolean passArgs = true;
//			Object[] arrowArgs = { "lineThickness", "8", "edgeLineStyle", "Solid" };   //, "edgeLineStyle", type.getSerializableString()
//			Map<String, String> argv = passArgs ? ezMap(arrowArgs) : null;
//			ArrowAnnotation arrow = arrowFactory.createAnnotation(ArrowAnnotation.class, networkView, argv);  //
//			arrow.setSource(src);
//			arrow.setTarget(targ);
//			arrow.setLineWidth(6);
//			arrow.setLineColor(discreteColors[i]);
//			arrow.setArrowType(ArrowEnd.SOURCE, "none");
//			arrow.setArrowType(ArrowEnd.TARGET, type);
////			annotationMgr.addAnnotation(arrow);
////			arrow.setCanvas("background");
//			group.addArrow(arrow);
//		}
//		return group;
//	}
	//------------------------------------------------------------------
	//------------------------------------------------------------------
	// continuous
	
	public GroupAnnotation addRampLegend(String title, int x, int y, int w, int h, ContinuousMapping<?, ?> continFn, Color color)
	{
		GroupAnnotation group = createGroupWithHeader( title,  x,  y,  w,  h);
		if (group == null) return null;
		addBorderBox(group, x, y, w, h);
		double minx = Double.MAX_VALUE, maxx = -Double.MAX_VALUE, maxy = -Double.MAX_VALUE;
		GeneralPath path = new GeneralPath();
		CyNetworkView networkView = controller.getNetworkView();

		if (continFn != null)
		{
			List<Point2D> pts = getPoints(continFn);
			for (Point2D pt : pts)
			{
				double X = pt.getX();
				double Y = pt.getY();
				minx = Math.min(minx, X);
				maxx = Math.max(maxx, X);
				maxy = Math.max(maxy, Y);
			}
//			for (Point2D pt : pts)
//				System.out.println(String.format("( %3.1f, %3.1f )", pt.getX(),pt.getY())); 	
			
			double xRange = ((double) w) / (maxx - minx);
			double yRange = ((double) h) / (maxy);				// - miny
//			System.out.println(String.format("X RANGE: ( %3.1f, %3.1f)  %3.1f", minx,maxx, (double) w)); 	
//			System.out.println(String.format("Y RANGE: ( %3.1f, %3.1f) %3.1f", miny,maxy, (double) h)); 	
//			System.out.println(String.format("RANGES: ( %3.1f, %3.1f)", xRange,yRange)); 	

			path.moveTo(x, y + h);
			path.lineTo(x , y + h - pts.get(0).getY() * yRange );
			for (Point2D pt : pts)
			{
				int xPixels = (int)(xRange * (pt.getX() - minx));
				int yPixels =  (int)(yRange * (pt.getY()));			// - miny
				
//				System.out.println(String.format("( %3.1f, %3.1f = %d, %d)", pt.getX(),pt.getY(), xPixels, yPixels)); 	
				path.lineTo(x + xPixels, y + h - yPixels);

			}
			path.lineTo(x + w, y + h);
			path.lineTo(x, y + h);
	        path.closePath();
		}
		else
		{
			minx = 0; 
			maxx = 4;
			maxy = 20;
			path.moveTo(x, y + h);
			path.lineTo(x, y + (0.8 * h));
			path.lineTo(x + w, y);
			path.lineTo(x + w, y + h);
			path.lineTo(x, y + h);
	        path.closePath();
		}
		
        Map<String,String> trapezoidArgs = new HashMap<String,String>();
		trapezoidArgs.put("x", "" + x);
		trapezoidArgs.put("y", "" + y);
		trapezoidArgs.put("width", "" + w);
		trapezoidArgs.put("height", "" + h);
		ShapeAnnotation trapezoid = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, trapezoidArgs);
		trapezoid.setShapeType(ShapeType.CUSTOM.name());
		trapezoid.setCustomShape(path);
		trapezoid.setFillColor(color);
		trapezoid.setBorderColor(Color.DARK_GRAY);
		trapezoid.setBorderWidth(1);
		trapezoid.setCanvas("background");

//		trapezoid.setCanvas("background");
//		annotationMgr.addAnnotation(trapezoid);
		group.addMember(trapezoid);		
		group.setCanvas("background");
		addTicks(x,y,w,h,minx, maxx, group, false);
		addYTicks(x,y,w,h,0, maxy, group);
		return group;

	}	
	//------------------------------------------------------------------
	// continuous

	public GroupAnnotation addFontSizeLegend(String title, int x, int y, Dimension inSize, double min, double max, Color color)
	{
		int w = inSize.width;  
		int h = inSize.height; 
		GroupAnnotation group = createGroupWithHeader( title,  x,  y,  w,  h);
		if (group == null) return null;
		addBorderBox(group, x, y, w, h);
		CyNetworkView networkView = controller.getNetworkView();
		
		String[] text = { "smallest", "small", "medium", "large", "largest"};
		int[] sizes = {10, 20, 30, 40, 50 };
		int margin = 18;
		int lineHeight = h / text.length;
		for (int i=0; i < text.length; i++)
		{
			int xx = x + margin;
			int yy = y + i * lineHeight + margin;
			Object[] rawArgs = { "x", xx, "y", yy, "width", w, "fontSize", sizes[i], "text", text[i]};
			Map<String,String> args = ezMap(rawArgs);
			TextAnnotation sample = textFactory.createAnnotation(TextAnnotation.class, networkView, args);
//			sample.setCanvas("background");
//			annotationMgr.addAnnotation(sample);
			group.addMember(sample);		
		}
		int FUDGE = 25;			// offset the ticks to match the text
		addTicks(x,y+FUDGE,w,h-(2 * FUDGE),min, max, group, true);
		group.setCanvas("background");
		return group;

	}

	//------------------------------------------------------------------
	// continuous
	public GroupAnnotation addNodeSizeLegend(String title, int x, int y, Dimension inSize, ContinuousMapping<?, ?> continFn, Color color, String shapeType)
	{
		float MARGIN = 2;
		BoundaryRangeValues<Double> range = getFunctionRange(continFn);
		double min = range.lesserValue;
		double max = range.greaterValue;
		List<Point2D> pts = getPoints(continFn);
		double[] nodeSize = new double[5];
		double total = 0;
		double maxSize = 0;
		for (int i=0; i < 5; i++)
		{
			nodeSize[i] = interpolate(pts, min + (i * (max - min) / 4));
			maxSize = Math.max(maxSize, nodeSize[i]);
			total += nodeSize[i] + 6 * MARGIN;
		}
		
		int w = inSize.width;  
		int h = Math.max((int) maxSize,inSize.height) + 30; 
		GroupAnnotation group = createGroupWithHeader( title,  x,  y,  (int) total,  h);
		if (group == null) return null;
//		addBorderBox(group, x, y, (int) total, h);
		CyNetworkView networkView = controller.getNetworkView();
		float LINE_HEIGHT = 25;
		float SWATCH_HEIGHT = LINE_HEIGHT + MARGIN;;
		float CELL_HEIGHT = SWATCH_HEIGHT + MARGIN;
		float CELL_WIDTH = 3* (SWATCH_HEIGHT + MARGIN);
		Font labelFont = getLabelFont();		
		int z = continFn.getPointCount();
		double width = max - min;
		float xx = MARGIN;
		float yy = MARGIN;
		for (int i=0; i < 5; i++)
		{
			double val = min + (i * width / 4) ;
			String s = formatValue(val, width, 2);
			if (continFn.getMappingColumnName().toLowerCase().contains("degree"))		// HACK degree -> integer
			{
				s = "" + (int) Math.round(val);
			}
			
			float siz = (float) nodeSize[i];
			float halfSize = siz /2;
			float left = x + xx;
			Object[] shapeArgs = { "x", left, "y", y + yy + h/2 - (siz/ 2) , "width", siz, "height", siz,  "shapeType" , shapeType };
			Map<String,String> strs = ezMap(shapeArgs);
			ShapeAnnotation shape = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, strs);
			shape.setFillColor(Color.lightGray);
			shape.setCanvas("background");
//				annotationMgr.addAnnotation(lineBox);
			group.addMember(shape);
			xx += nodeSize[i] + 12;

			int halfStringWidth = 60;
			float HALF_CELL_HEIGHT = CELL_HEIGHT / 2.0f;
			float dx = xx + CELL_WIDTH-halfStringWidth;
			float dy = yy + CELL_HEIGHT - 30;
			Object[] textArgs = { "x", left + halfSize - 10, "y", y + dy - HALF_CELL_HEIGHT + h/2, "width", 200, "height", CELL_HEIGHT, "text", s};
			strs = ezMap(textArgs);
			strs.put("fontFamily", labelFont.getFontName());
			strs.put("fontStyle", "" + labelFont.getStyle());
			strs.put("fontSize", "" + labelFont.getSize());
			TextAnnotation textBox = textFactory.createAnnotation(TextAnnotation.class, networkView, strs);
//			textBox.setCanvas("background");
			group.addMember(textBox);
		}
		int FUDGE = 25;			// offset the ticks to match the text
//		addTicks(x,y+FUDGE,w,h-(2 * FUDGE),min, max, group, true);
		group.setCanvas("background");
		return group;

	}
	//------------------------------------------------------------------
	// continuous

	public GroupAnnotation addGradientLegend(String title, int x, int y, int w, int h, ContinuousMapping<?, ?> fn)
	{
		Object pts = fn.getAllPoints();
		VisualProperty<?> prop = fn.getVisualProperty();
//		String dispName = prop.getDisplayName();
		@SuppressWarnings("unchecked")
		List<ContinuousMappingPoint<?, ?>> list = ((List<ContinuousMappingPoint<?, ?>>) pts);
//		int listsize = list.size();
		

		double v = 0;
		double minimum = Double.MAX_VALUE;
		double maximum = -Double.MAX_VALUE;
		for (ContinuousMappingPoint<?, ?> pt : list)
		{
			Object o = pt.getValue();
			v = (double) (1.0 * (double) o);
//			v = (double) pt.getValue();
			minimum = Math.min(minimum, (Double) v);
			maximum = Math.max(maximum, (Double) v);
		}
		double range = maximum - minimum;
    // System.out.println("range = "+minimum+","+maximum);
		List<Double> stopList = new ArrayList<Double>();
		List<Color> colorList = new ArrayList<Color>();
//		double prevVal = Double.MIN_VALUE;
		double EPSILON = -0.0001;
		double lastVal = minimum;
    // System.out.println("list.size = "+list.size());
		for (int i = 0; i < list.size(); i++)
		{
			ContinuousMappingPoint<?, ?> pt = list.get(i);
			boolean isFirst = (i == 0);
			boolean isLast = (i == list.size() - 1);
			
			BoundaryRangeValues<?> vals = pt.getRange();
			Object o = pt.getValue();
			v = (double) (1.0 * (double) o);
			double stop = ((v - minimum) / range);

      colorList.add((Color) vals.equalValue);
      stopList.add(Math.max(0,  stop));

//			if (v instanceof Double)
//			{
//				if (((Double) v) <= prevVal) continue;
//				prevVal = (Double) pt.getValue();
//				float value = ((Double) pt.getValue()).floatValue();
//				System.out.println(String.format("value = %3.2f stop = %3.2f", value, stops[i]));
//			}
		}
		int size = stopList.size();
		float[] stops = new float[size];
		Color[] colors = new Color[size];
		for (int j=0; j<size; j++)
		{
			stops[j] = stopList.get(j).floatValue();
			colors[j] = colorList.get(j);
      if (verbose)
  			System.out.println(String.format("Stop: %7.5f color: %s", stops[j], colors[j] ));
		}
		
		return addGradientLegend(title, x, y, w, h, minimum, maximum, colors, stops);
	}
	
	public GroupAnnotation addGradientLegend(String title, int x, int y, int w, int h, double min, double max, Color[] colors, float[] stops)
	{
		GroupAnnotation group = createGroupWithHeader( title,  x,  y,  w,  h);
		if (group == null) return null;
		ShapeAnnotation gradientBox = addBorderBox(group, x, y, w, h);
		Point2D start = new Point2D.Float(0, 0);
		Point2D end = new Point2D.Float(1f,0f);
		LinearGradientPaint p = new LinearGradientPaint(start, end, stops, colors);		
		gradientBox.setFillColor(p);	
		addTicks(x,y,w,h,min, max, group, false);
		
// testing:
//		
//		ShapeAnnotation gradientBox2 = addBorderBox(group, x, y + h, w, h);
//		int size = colors.length-3;
//		int chunkWidth = w / size;
//		for (int i=1; i<= size; i++)
//		{
//			ShapeAnnotation sub = addBorderBox(group, x, y + h, chunkWidth, h);
//			Point2D.Double pt1 = new Point2D.Double(0, 0);
//			Point2D.Double pt2 = new Point2D.Double(1, 0);
//			GradientPaint subpaint = new GradientPaint(pt1, colors[i], pt2, colors[i+1]);
//			sub.setFillColor(subpaint);	
////			System.out.println(String.format("stop: %7.3d color: %s", stops[i], colors[i] ));
//		}
//		ShapeAnnotation gradientBox3 = addBorderBox(group,  x, y+ h + h, w, h);
//		
////		for (int i=0; i< colors.length; i++)
////			System.out.println(String.format("stop: %7.3f color: %s", stops[i], colors[i] ));
//		start = new Point2D.Float(0, 0);
//		end = new Point2D.Float(1f,0f);
//		colors[0] = Color.RED;
//		colors[1] = Color.GREEN;
//		colors[2] = Color.WHITE;
//		colors[3] = Color.YELLOW;
//		colors[4] = Color.CYAN;
//		
//		
//		LinearGradientPaint paint = new LinearGradientPaint(start, end, stops, colors);		
//		gradientBox3.setFillColor(paint);	
//
		
		return group;
	}
	
	//--------SUBCOMPONENTS-----------------------------------------------------

	private GroupAnnotation createGroupWithHeader(String title, int x, int y, int w, int h)
	{
		CyNetworkView networkView = controller.getNetworkView();
		Font labelFont = getLabelFont();
		int FONTSIZE = labelFont.getSize();
		String fontFamily = labelFont.getFamily();
		String[] groupArgs = { "x", "" + x, "y", "" + y,  "width", "" + w,  "height", "" + h};
		GroupAnnotation group = groupFactory.createAnnotation(GroupAnnotation.class, networkView, ezMap(groupArgs));
		if (group == null) return null;
		group.setName(title);
		group.setCanvas("background");
		float LINE_HEIGHT = 28;
		Object[] titleArgs = { "x", x, "y", y-LINE_HEIGHT, "width", w, "height", LINE_HEIGHT, "text", title};
		Map<String,String> strs = ezMap(titleArgs);
		strs.put("fontFamily", fontFamily);
		strs.put("fontStyle", "" + labelFont.getStyle());
		strs.put("fontSize", "" + FONTSIZE);
	
		TextAnnotation titleBox = textFactory.createAnnotation(TextAnnotation.class, networkView, strs);
		titleBox.setName(title);
		titleBox.setCanvas("background");
		group.addMember(titleBox);
		group.setCanvas("background");
		group.setName("legend");
		return group;
			
	}
	//------------------------------------------------------------------
	private ShapeAnnotation addBorderBox(GroupAnnotation group, int x, int y, int w, int h) {
		Map<String,String> borderArgs = new HashMap<String,String>();
		borderArgs.put("x", "" + x);
		borderArgs.put("y", "" + y);
		borderArgs.put("width", "" + w);
		borderArgs.put("height", "" + h);
		borderArgs.put("shapeType", "Rectangle");
		CyNetworkView networkView = controller.getNetworkView();
		ShapeAnnotation borderBox = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, borderArgs);
		borderBox.setCanvas("background");
		borderBox.moveAnnotation(new Point2D.Double(x,y));
		group.addMember(borderBox);
		group.setCanvas("background");
		group.setName("legend");
		return borderBox;
	}
	//------------------------------------------------------------------

	private void addTicks(int x, int y, int w, int h, double min, double max,GroupAnnotation group, boolean orientVertically)
	{
		int TICKS = 5;
		int TICKWIDTH = 10;
		int LABELWIDTH = 35;
		int LABELHEIGHT = 15;
		Font labelFont = getLabelFont();
		int FONTSIZE = labelFont.getSize();
		String fontFamily = labelFont.getFamily();
		double BORDERWIDTH = 1.5;
		RIGHT_MARGIN = orientVertically ? TICKWIDTH + LABELWIDTH : 0;
		ShapeAnnotation[] ticks = new ShapeAnnotation[TICKS];
		TextAnnotation[] vals = new TextAnnotation[TICKS];
		CyNetworkView networkView = controller.getNetworkView();
	
		for (int t = 0; t < TICKS; t++)
		{
			double xt = orientVertically ? (x + w) : (x + (t * w / 4));
			double yt = orientVertically ? (y + (t * h / 4.0)) : (y + h);
			if (t > TICKS / 2) yt-= BORDERWIDTH;
			
			Map<String,String> tickArgs = new HashMap<String,String>();
			tickArgs.put("x", "" + xt);
			tickArgs.put("y", "" + yt);
			tickArgs.put("width", orientVertically ? "" + TICKWIDTH : "1");
			tickArgs.put("height", orientVertically ? "1" : "" + TICKWIDTH);
			tickArgs.put("shapeType", "Rectangle");
			ticks[t] = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, tickArgs);
			ticks[t].setName("tick");
			ticks[t].setFillColor(Color.BLACK);
			ticks[t].setBorderWidth(BORDERWIDTH);
			ticks[t].setCanvas("background");
			group.addMember(ticks[t]);
	
			Map<String,String> tickLabels = new HashMap<String,String>();
			double val = min + ((float) t / (TICKS-1)) * (max - min);
			String formattedStr = formatValue(val, max - min, 1);
			tickLabels.put("text", "" + formattedStr);
			int strWidth = getStringWidth(formattedStr, labelFont);
			int halfStringWidth = strWidth / 2;
			tickLabels.put("x", orientVertically ? "" + (xt  + 5 + TICKWIDTH) : ("" + (xt - halfStringWidth)));
			tickLabels.put("y", orientVertically ? "" + (yt-FONTSIZE/2.0) : ("" + (int) (yt  + 5 + TICKWIDTH)));
			tickLabels.put("width", "" + LABELWIDTH);
			tickLabels.put("height", "" + LABELHEIGHT);
			tickLabels.put("fontSize", "" + FONTSIZE);
			tickLabels.put("fontFamily", fontFamily);
			tickLabels.put("fontStyle", "" + Font.PLAIN);

			vals[t] = textFactory.createAnnotation(TextAnnotation.class, networkView, tickLabels);
			vals[t].setCanvas("background");
			vals[t].setName("label");
			group.addMember(vals[t]);
			
		}
	}

	private void addYTicks(int x, int y, int w, int h, double zero, double max, GroupAnnotation group)
	{
		int TICKS = 2;
		int TICKWIDTH = 10;
		int LABELWIDTH = 35;
		int LABELHEIGHT = 15;
		Font labelFont = getLabelFont();
		int FONTSIZE = labelFont.getSize();
		String fontFamily = labelFont.getFamily();
		double BORDERWIDTH = 1.5;
		RIGHT_MARGIN = TICKWIDTH + LABELWIDTH;
		ShapeAnnotation[] ticks = new ShapeAnnotation[TICKS];
		TextAnnotation[] vals = new TextAnnotation[TICKS];
		CyNetworkView networkView = controller.getNetworkView();
		
		for (int t = 0; t < TICKS; t++)
		{
			double xt = x - TICKWIDTH;
			double yt = y + h - (t * h);
			
			Map<String,String> tickArgs = new HashMap<String,String>();
			tickArgs.put("x", "" + xt);
			tickArgs.put("y", "" + yt);
			tickArgs.put("width", "" + TICKWIDTH);
			tickArgs.put("height", "1");
			tickArgs.put("shapeType", "Rectangle");
			ticks[t] = shapeFactory.createAnnotation(ShapeAnnotation.class, networkView, tickArgs);
			ticks[t].setFillColor(Color.BLACK);
			ticks[t].setBorderWidth(BORDERWIDTH);
			ticks[t].setName("tick");
			ticks[t].setCanvas("background");
			group.addMember(ticks[t]);
	
			Map<String,String> tickLabels = new HashMap<String,String>();
			double val = zero + t * (max - zero);
			String formattedStr = formatValue(val, max, 0);
			tickLabels.put("text", "" + formattedStr);
			int strWidth = getStringWidth(formattedStr, labelFont);
//			int halfStringWidth = strWidth / 2;
			tickLabels.put("x", "" + (xt - strWidth - 5));
			tickLabels.put("y", "" + (yt -FONTSIZE/2.0));
			tickLabels.put("width", "" + LABELWIDTH);
			tickLabels.put("height", "" + LABELHEIGHT);
			tickLabels.put("fontSize", "" + FONTSIZE);
			tickLabels.put("fontFamily", fontFamily);
			tickLabels.put("fontStyle", "" + Font.PLAIN);

			vals[t] = textFactory.createAnnotation(TextAnnotation.class, networkView, tickLabels);
			vals[t].setName("label");
			vals[t].setCanvas("background");
			group.addMember(vals[t]);
			
		}
	}
	
	int getStringWidth(String text, Font font)
	{
		return (int) textBox(text, font).getWidth();
	}

	int getStringHeight(String text, Font font)
	{
		return (int) textBox(text, font).getHeight();
	}

	Dimension textBox(String text, Font font)
	{
		Rectangle2D bounds = (font.getStringBounds(text, fontRenderContext));
		int w =  (int) bounds.getWidth();
		int h = (int) bounds.getHeight();
		return new Dimension(w,h);
	}
	//------------------  UTILITY -----------------------------------------------
	public	static Map<String,String> ezMap(Object[] elems) {
		    final Map<String,String> map = new HashMap<String,String>();
		    for (int i = 0; i < elems.length-1; i += 2) 
		      map.put(elems[i].toString(), elems[i+1].toString());
		    return map;
		  }

		private String getType(Object v) {
			if (v == null) return "";
			 String s = v.getClass().toString();
			 int idx = s.lastIndexOf(".");
			 String sub = idx < 0 ? s : s.substring(idx+1);
			 return sub;
		}

		private boolean isNumeric(Object v) { return v instanceof Double || v instanceof Float || v instanceof Integer; }
		private boolean isFontSize(Object v) {  		return v instanceof Font;	}
		private boolean isNodeSize(Object v) {  		return v instanceof Double;	}
		private boolean isStroke(Object v) { 		return v instanceof LineType;	}

		public TextAnnotation createTextAnnotation(Class<TextAnnotation> type, CyNetworkView view, Map<String, String> argMap) {
			return textFactory.createAnnotation(type, view, argMap);
		}

		public ShapeAnnotation createShapeAnnotation(Class<ShapeAnnotation> type, CyNetworkView view, Map<String, String> argMap) {
			return shapeFactory.createAnnotation(type, view, argMap);
		}


}
