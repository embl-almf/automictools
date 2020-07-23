package automic.geom;

public class Point3D {
	private Double x;
	private Double y;
	private Double z;
	
	public Point3D(Double _x, Double _y, Double _z) {
		x=_x;
		y=_y;
		z=_z;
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
	
	public void setX(Double _x) {
		x=_x;
	}
	
	public void setY(Double _y) {
		y=_y;
	}
	
	public void setZ(Double _z) {
		z=_z;
	}
	


}
