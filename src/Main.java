import java.util.ArrayList;
import java.util.Scanner;

enum Purpose {
    BASIC, ELECTRIC, PLUMBING, CONSTRUCTION;

    public String name2() {
        if (this == BASIC) return "базовый";
        if (this == ELECTRIC) return "электрический";
        if (this == PLUMBING) return "сантехнический";
        return "строительный";
    }
}

class Vehicle {
    private int id;
    private double speed;
    private int recoveryTime;
    private boolean broken;
    private boolean free;
    private int repairLeft;

    public Vehicle(int id, double speed, int recoveryTime) {
        this.id = id;
        this.speed = speed;
        this.recoveryTime = recoveryTime;
        this.broken = false;
        this.free = true;
        this.repairLeft = 0;
    }

    public int getId() { return id; }
    public double getSpeed() { return speed; }
    public boolean isBroken() { return broken; }
    public boolean isFree() { return free; }
    public void setFree(boolean f) { this.free = f; }

    public void breakIt() {
        broken = true;
        free = false;
        repairLeft = recoveryTime;
    }

    public void recoverStep() {
        if (broken) {
            repairLeft = repairLeft - 1;
            if (repairLeft <= 0) {
                broken = false;
                free = true;
            }
        }
    }
}

class Equipment {
    private int id;
    private Purpose purpose;
    private boolean needTool;
    private double wear;
    private double wearStep;
    private double distance;

    public Equipment(int id, Purpose purpose, boolean needTool, double wearStep) {
        this.id = id;
        this.purpose = purpose;
        this.needTool = needTool;
        this.wearStep = wearStep;
        this.wear = 0;
    }

    public int getId() { return id; }
    public Purpose getPurpose() { return purpose; }
    public boolean isNeedTool() { return needTool; }
    public double getWear() { return wear; }
    public double getDistance() { return distance; }
    public void setDistance(double d) { this.distance = d; }

    public void addWear() {
        if (wear < 100) {
            wear = wear + wearStep;
            if (wear > 100) wear = 100;
        }
    }

    public boolean isBroken() { return wear >= 100; }
    public void repair() { wear = 0; }
}

class House {
    private int id;
    private double distance;
    private ArrayList<Equipment> equipment;

    public House(int id, double distance) {
        this.id = id;
        this.distance = distance;
        this.equipment = new ArrayList<Equipment>();
    }

    public int getId() { return id; }
    public double getDistance() { return distance; }
    public ArrayList<Equipment> getEquipment() { return equipment; }

    public void addEquipment(Equipment e) {
        e.setDistance(distance);
        equipment.add(e);
    }
}

class Brigade {
    private int id;
    private Purpose spec;
    private boolean canTool;
    private int repairTime;
    private Vehicle vehicle;
    private int state;
    private int timeLeft;
    private double spentTime;
    private Equipment target;
    private House targetHouse;

    public Brigade(int id, Purpose spec, boolean canTool, int repairTime, Vehicle vehicle) {
        this.id = id;
        this.spec = spec;
        this.canTool = canTool;
        this.repairTime = repairTime;
        this.vehicle = vehicle;
        if (vehicle != null) vehicle.setFree(false);
        this.state = 0;
    }

    public int getId() { return id; }
    public Purpose getSpec() { return spec; }
    public boolean isCanTool() { return canTool; }
    public int getState() { return state; }
    public Vehicle getVehicle() { return vehicle; }
    public double getSpentTime() { return spentTime; }

    public boolean hasVehicle() { return vehicle != null && !vehicle.isBroken(); }
    public boolean isFree() { return state == 0; }

    public double getSpeed() {
        if (hasVehicle()) return vehicle.getSpeed();
        return 1;
    }

    public boolean canDo(Equipment e) {
        if (e.getPurpose() != Purpose.BASIC && e.getPurpose() != spec) return false;
        if (e.isNeedTool() && (!canTool || !hasVehicle())) return false;
        return true;
    }

    public void giveJob(Equipment e, House h) {
        target = e;
        targetHouse = h;
        state = 1;
        spentTime = 0;
        timeLeft = travelTime(h.getDistance());
    }

    private int travelTime(double distance) {
        int t = (int) Math.ceil(distance / getSpeed());
        if (t < 1) t = 1;
        return t;
    }

    public boolean work(ArrayList<Vehicle> vehicles) {
        if (state == 0) return false;

        if ((state == 1 || state == 3) && hasVehicle()) {
            if (Math.random() < 0.02) {
                vehicle.breakIt();
                vehicle = takeFreeVehicle(vehicles);
                if (vehicle != null) vehicle.setFree(false);
            }
        }

        spentTime = spentTime + 1;
        timeLeft = timeLeft - 1;
        if (timeLeft > 0) return false;

        if (state == 1) {
            state = 2;
            timeLeft = repairTime;
            return false;
        }
        if (state == 2) {
            state = 3;
            timeLeft = travelTime(targetHouse.getDistance());
            return false;
        }
        target.repair();
        state = 0;
        return true;
    }

    public Equipment getTarget() { return target; }

    private Vehicle takeFreeVehicle(ArrayList<Vehicle> vehicles) {
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            if (v.isFree() && !v.isBroken()) return v;
        }
        return null;
    }

    public String stateText() {
        if (state == 0) return "ожидает";
        if (state == 1) return "едет на ремонт";
        if (state == 2) return "ремонтирует";
        return "возвращается с ремонта";
    }
}

public class Main {
    private static ArrayList<Vehicle> vehicles = new ArrayList<Vehicle>();
    private static ArrayList<Brigade> brigades = new ArrayList<Brigade>();
    private static ArrayList<House> houses = new ArrayList<House>();
    private static ArrayList<Equipment> queue = new ArrayList<Equipment>();
    private static ArrayList<House> queueHouse = new ArrayList<House>();

    private static int time = 0;

    private static int totalCount = 0;
    private static double totalTime = 0;
    private static int[] cntByPurpose = new int[4];
    private static double[] timeByPurpose = new double[4];
    private static int toolCount = 0;
    private static double toolTime = 0;
    private static int noToolCount = 0;
    private static double noToolTime = 0;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Имитация работы ремонтных бригад ЖЭУ ===");

        int vCount = readInt(sc, "Количество транспортных средств: ", 3);
        int bCount = readInt(sc, "Количество бригад: ", 4);
        int hCount = readInt(sc, "Количество домов: ", 3);
        int eqCount = readInt(sc, "Количество оборудования в доме: ", 4);

        for (int i = 0; i < vCount; i++) {
            vehicles.add(new Vehicle(i + 1, 3 + i, 10 + i * 2));
        }

        Purpose[] all = Purpose.values();
        int vi = 0;
        for (int i = 0; i < bCount; i++) {
            Purpose spec = all[i % 4];
            boolean tool = (i % 2 == 0);
            int repairTime = 5 + (i % 3);
            Vehicle v = null;
            if (i % 2 == 0 && vi < vehicles.size()) {
                v = vehicles.get(vi);
                vi++;
            }
            brigades.add(new Brigade(i + 1, spec, tool, repairTime, v));
        }

        int eqId = 1;
        for (int i = 0; i < hCount; i++) {
            House h = new House(i + 1, 5 + i * 10);
            for (int j = 0; j < eqCount; j++) {
                Purpose p = all[(i + j) % 4];
                boolean tool = ((i + j) % 3 == 0);
                h.addEquipment(new Equipment(eqId, p, tool, 2 + (j % 3)));
                eqId++;
            }
            houses.add(h);
        }

        boolean run = true;
        while (run) {
            System.out.println();
            System.out.println("Время: " + time);
            System.out.println("1 - сделать N шагов");
            System.out.println("2 - среднее время ремонта (по назначению)");
            System.out.println("3 - сравнение со специнструментом и без");
            System.out.println("4 - список бригад");
            System.out.println("5 - список оборудования с износом > X");
            System.out.println("0 - выход");
            int cmd = readInt(sc, "Команда: ", 0);

            if (cmd == 1) {
                int n = readInt(sc, "Сколько шагов: ", 10);
                for (int i = 0; i < n; i++) step();
                System.out.println("Сделано " + n + " шагов.");
            } else if (cmd == 2) {
                showAverage();
            } else if (cmd == 3) {
                showToolCompare();
            } else if (cmd == 4) {
                System.out.println("Сортировка: 0-нет, 1-по транспорту, 2-по назначению, 3-по состоянию");
                int m = readInt(sc, "Режим: ", 0);
                showBrigades(m);
            } else if (cmd == 5) {
                int x = readInt(sc, "Минимальный износ %: ", 50);
                System.out.println("Сортировка: 0-нет, 1-по удалённости, 2-по назначению");
                int m = readInt(sc, "Режим: ", 0);
                showEquipment(x, m);
            } else if (cmd == 0) {
                run = false;
            }
        }
        System.out.println("Конец.");
    }

    private static void step() {
        time++;

        for (int i = 0; i < vehicles.size(); i++) {
            vehicles.get(i).recoverStep();
        }

        for (int i = 0; i < houses.size(); i++) {
            House h = houses.get(i);
            for (int j = 0; j < h.getEquipment().size(); j++) {
                Equipment e = h.getEquipment().get(j);
                boolean was = e.isBroken();
                e.addWear();
                if (!was && e.isBroken()) {
                    queue.add(e);
                    queueHouse.add(h);
                }
            }
        }

        for (int i = 0; i < brigades.size(); i++) {
            Brigade b = brigades.get(i);
            boolean done = b.work(vehicles);
            if (done) saveStat(b.getTarget(), b.getSpentTime());
        }

        for (int i = 0; i < queue.size(); i++) {
            Equipment e = queue.get(i);
            House h = queueHouse.get(i);
            for (int j = 0; j < brigades.size(); j++) {
                Brigade b = brigades.get(j);
                if (b.isFree() && b.canDo(e)) {
                    b.giveJob(e, h);
                    queue.remove(i);
                    queueHouse.remove(i);
                    i--;
                    break;
                }
            }
        }
    }

    private static void saveStat(Equipment e, double t) {
        totalCount++;
        totalTime += t;
        int p = e.getPurpose().ordinal();
        cntByPurpose[p]++;
        timeByPurpose[p] += t;
        if (e.isNeedTool()) {
            toolCount++;
            toolTime += t;
        } else {
            noToolCount++;
            noToolTime += t;
        }
    }

    private static void showAverage() {
        System.out.println("--- Среднее время ремонта ---");
        if (totalCount == 0) {
            System.out.println("Ремонтов ещё не было.");
            return;
        }
        System.out.println("Всего ремонтов: " + totalCount + ", среднее время: " + (totalTime / totalCount));
        Purpose[] all = Purpose.values();
        for (int i = 0; i < 4; i++) {
            if (cntByPurpose[i] > 0) {
                System.out.println("  " + all[i].name2() + ": " + cntByPurpose[i] + " шт, среднее " + (timeByPurpose[i] / cntByPurpose[i]));
            } else {
                System.out.println("  " + all[i].name2() + ": ремонтов нет");
            }
        }
    }

    private static void showToolCompare() {
        System.out.println("--- Специнструмент / без ---");
        if (toolCount > 0)
            System.out.println("Со специнструментом: " + toolCount + " шт, среднее " + (toolTime / toolCount));
        else
            System.out.println("Со специнструментом: ремонтов нет");
        if (noToolCount > 0)
            System.out.println("Без специнструмента: " + noToolCount + " шт, среднее " + (noToolTime / noToolCount));
        else
            System.out.println("Без специнструмента: ремонтов нет");
    }

    private static void showBrigades(int mode) {
        ArrayList<Brigade> list = new ArrayList<Brigade>(brigades);
        for (int i = 0; i < list.size(); i++) {
            for (int j = 0; j < list.size() - 1; j++) {
                Brigade a = list.get(j);
                Brigade b = list.get(j + 1);
                boolean swap = false;
                if (mode == 1 && key1(a) > key1(b)) swap = true;
                if (mode == 2 && a.getSpec().ordinal() > b.getSpec().ordinal()) swap = true;
                if (mode == 3 && a.getState() > b.getState()) swap = true;
                if (swap) {
                    list.set(j, b);
                    list.set(j + 1, a);
                }
            }
        }
        System.out.println("--- Бригады ---");
        for (int i = 0; i < list.size(); i++) {
            Brigade b = list.get(i);
            String v = b.hasVehicle() ? ("ТС#" + b.getVehicle().getId() + " v=" + b.getVehicle().getSpeed()) : "пешком";
            System.out.println("Бригада #" + b.getId() + " | спец: " + b.getSpec().name2()
                    + " | инструмент: " + (b.isCanTool() ? "да" : "нет")
                    + " | " + v + " | " + b.stateText());
        }
    }

    private static int key1(Brigade b) {
        if (b.hasVehicle()) return 0;
        return 1;
    }

    private static void showEquipment(double minWear, int mode) {
        ArrayList<Equipment> list = new ArrayList<Equipment>();
        for (int i = 0; i < houses.size(); i++) {
            ArrayList<Equipment> eq = houses.get(i).getEquipment();
            for (int j = 0; j < eq.size(); j++) {
                if (eq.get(j).getWear() > minWear) list.add(eq.get(j));
            }
        }
        for (int i = 0; i < list.size(); i++) {
            for (int j = 0; j < list.size() - 1; j++) {
                Equipment a = list.get(j);
                Equipment b = list.get(j + 1);
                boolean swap = false;
                if (mode == 1 && a.getDistance() > b.getDistance()) swap = true;
                if (mode == 2 && a.getPurpose().ordinal() > b.getPurpose().ordinal()) swap = true;
                if (swap) {
                    list.set(j, b);
                    list.set(j + 1, a);
                }
            }
        }
        System.out.println("--- Оборудование с износом > " + minWear + "% ---");
        if (list.size() == 0) {
            System.out.println("Нет такого.");
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            Equipment e = list.get(i);
            System.out.println("Оборуд. #" + e.getId() + " | " + e.getPurpose().name2()
                    + " | инструмент: " + (e.isNeedTool() ? "да" : "нет")
                    + " | удалённость: " + e.getDistance()
                    + " | износ: " + e.getWear() + "%");
        }
    }

    private static int readInt(Scanner sc, String text, int def) {
        System.out.print(text);
        String s = sc.nextLine().trim();
        if (s.equals("")) return def;
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return def;
        }
    }
}
