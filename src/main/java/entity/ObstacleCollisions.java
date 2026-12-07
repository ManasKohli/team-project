package entity;

// Finds where a ball overlaps an obstacle and which way to push it out.
// Every shape uses the same idea: find the point on the shape closest to the ball's centre.
// If that point is closer than the ball's radius, the ball overlaps; the push goes from that
// point toward the centre. A centre that is already inside a shape is pushed out the nearest way.
// - Building: a box from base to top. It has no bottom face, so balls are never pushed down.
// - Tree: a thin vertical cylinder (the trunk) plus a sphere (the canopy).

final class ObstacleCollisions {

    /** Which way to push the ball (unit length) and how far, in metres. */
    static final class Contact {
        final Vector3D normal;
        final double depth;

        private Contact(Vector3D normal, double depth) {
            this.normal = normal;
            this.depth = depth;
        }
    }

    private static final Vector3D UP = new Vector3D(0, 0, 1);

    private ObstacleCollisions() {
    }

    /** The first overlap between the ball and this obstacle, or null if they do not touch. */
    static Contact find(Obstacle obstacle, Vector3D centre, double radius) {
        if (obstacle.getKind() == Obstacle.Kind.BUILDING) {
            return box(obstacle, centre, radius);
        }
        Contact canopy = canopy(obstacle, centre, radius);
        return canopy != null ? canopy : trunk(obstacle, centre, radius);
    }

    private static Contact box(Obstacle box, Vector3D p, double radius) {
        double minX = box.getX() - box.getWidth() / 2;
        double maxX = box.getX() + box.getWidth() / 2;
        double minY = box.getY() - box.getDepth() / 2;
        double maxY = box.getY() + box.getDepth() / 2;
        Vector3D closest = new Vector3D(clamp(p.getX(), minX, maxX), clamp(p.getY(), minY, maxY),
                clamp(p.getZ(), box.getBase(), box.top()));
        Vector3D away = p.subtract(closest);
        double distance = away.length();
        if (distance >= radius) {
            return null;
        }
        if (distance > 0) {
            return new Contact(away.scale(1 / distance), radius - distance);
        }
        // The centre is inside the box: leave through the nearest wall or the roof.
        double[] gaps = {p.getX() - minX, maxX - p.getX(), p.getY() - minY, maxY - p.getY(),
                box.top() - p.getZ()};
        Vector3D[] normals = {new Vector3D(-1, 0, 0), new Vector3D(1, 0, 0),
                new Vector3D(0, -1, 0), new Vector3D(0, 1, 0), UP};
        int nearest = 0;
        for (int i = 1; i < gaps.length; i++) {
            if (gaps[i] < gaps[nearest]) {
                nearest = i;
            }
        }
        return new Contact(normals[nearest], gaps[nearest] + radius);
    }

    private static Contact canopy(Obstacle tree, Vector3D p, double radius) {
        Vector3D centre = new Vector3D(tree.getX(), tree.getY(), tree.canopyCentreZ());
        Vector3D away = p.subtract(centre);
        double distance = away.length();
        double reach = tree.canopyRadius() + radius;
        if (distance >= reach) {
            return null;
        }
        Vector3D normal = distance > 0 ? away.scale(1 / distance) : UP;
        return new Contact(normal, reach - distance);
    }

    private static Contact trunk(Obstacle tree, Vector3D p, double radius) {
        double z = clamp(p.getZ(), tree.getBase(), tree.canopyCentreZ());
        double dx = p.getX() - tree.getX();
        double dy = p.getY() - tree.getY();
        double across = Math.hypot(dx, dy);
        if (across >= Obstacle.TRUNK_RADIUS + radius) {
            return null;
        }
        if (across <= Obstacle.TRUNK_RADIUS && z == p.getZ()) {
            // The centre is inside the trunk: push straight out sideways.
            Vector3D sideways = across > 0 ? new Vector3D(dx / across, dy / across, 0)
                    : new Vector3D(1, 0, 0);
            return new Contact(sideways, Obstacle.TRUNK_RADIUS - across + radius);
        }
        double scale = across > Obstacle.TRUNK_RADIUS ? Obstacle.TRUNK_RADIUS / across : 1;
        Vector3D closest = new Vector3D(tree.getX() + dx * scale, tree.getY() + dy * scale, z);
        Vector3D away = p.subtract(closest);
        double distance = away.length();
        if (distance >= radius) {
            return null;
        }
        Vector3D normal = distance > 0 ? away.scale(1 / distance) : UP;
        return new Contact(normal, radius - distance);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
