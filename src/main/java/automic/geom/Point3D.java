package automic.geom;

public class Point3D {
	private Double x;
	private Double y;
	private Double z;
	
	private String name = "";
	
	public Point3D(Double _x, Double _y, Double _z) {
		x=_x;
		y=_y;
		z=_z;
	}
	

	public Point3D(Integer _xInt, Integer _yInt, Integer _zInt) {
		x=(_xInt==null)?null:Double.valueOf(_xInt);
		y=(_yInt==null)?null:Double.valueOf(_yInt);
		z=(_zInt==null)?null:Double.valueOf(_zInt);
	}

	
	public Double getX(){
		return x;
	}
	
	public Double getY(){
		return y;
	}

	public Double getZ(){
		return z;
	}
	
	public Integer getXInteger(){
		if (x==null)
			return null;
		return x.intValue();
	}
	
	public Integer getYInteger(){
		if (y==null)
			return null;
		return y.intValue();
	}

	public Integer getZInteger(){
		if (z==null)
			return null;
		return z.intValue();
	}
	
	
	public void setX(Double _x) {
		x=_x;
	}
	
	public void setY(Double _y) {
		y=_y;
	}
	
	public void setZ(Double _z) {
		z=_z;
	}


	public String getName() {
		return name;
	}


	public void setName(String name) {
		this.name = name;
	}
	


}
