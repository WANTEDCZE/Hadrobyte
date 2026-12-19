package cz.belohoubek.hadrobyte.game;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import cz.belohoubek.hadrobyte.game.SnakeEngine.*;

public final class ArcadeTests {
    private static int checks;
    private static void check(boolean ok,String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    private static SnakeEngine engine() { return new SnakeEngine(24,24,new Random(137)); }

    private static void maps() {
        for (Mode mode : Mode.values()) {
            SnakeEngine game=engine();
            boolean[][] seen=new boolean[24][24];
            ArrayDeque<Cell> queue=new ArrayDeque<>();
            queue.add(new Cell(12,12));
            int reachable=0;
            while(!queue.isEmpty()) {
                Cell c=queue.remove();
                if (c.x<0 || c.x>=24 || c.y<0 || c.y>=24 || seen[c.y][c.x] || mode.wall(c.x,c.y)) continue;
                seen[c.y][c.x]=true;
                reachable++;
                for (Direction d : Direction.values()) queue.add(new Cell(c.x+d.dx,c.y+d.dy));
            }
            check(reachable==576-mode.obstacles(),"Unreachable area on "+mode);
            check(mode.hasWalls()==(reachable<576),"Map type");
            for (int i=0;i<500;i++) {
                game.reset(mode,1+i%9);
                Cell food=game.getFood();
                check(seen[food.y][food.x] && !game.getSnake().contains(food),"Invalid food placement");
                for(Cell c:game.getSnake()) check(seen[c.y][c.x],"Starting cell blocked");
                String save=game.serialize();
                check(game.restore(save) && game.serialize().equals(save),"Invalid round trip");
            }
        }
        System.out.println("  PASS all six boards connected and 3000 legal starts");
    }
    private static String snapshot(String mode, String body) {
        return "ARCADE1|24|24|"+mode+"|PAUSED|3|0|0|RIGHT|2,2|"+body+"|100|-|0";
    }
    private static void collisions() {
        SnakeEngine game=engine();
        String[] cases={snapshot("ISLANDS","3,4;2,4;1,4"),snapshot("GATES","5,6;4,6;3,6"),
                        snapshot("MAZE","5,8;4,8;4,9"),snapshot("MAZE","23,12;22,12;21,12")};
        for(String saved:cases) {
            check(game.restore(saved),"Map fixture "+saved);
            game.resume();
            check(game.step(150)==StepResult.CRASHED,"Wall collision");
            check(game.restore(game.serialize()),"Restore after crash");
        }
        check(game.restore(snapshot("SPRINT","23,12;22,12;21,12")),"Sprint start");
        game.resume();
        check(game.step(500)==StepResult.MOVED && game.getSnake().get(0).x==0,"Sprint wraps");
        check(game.step(59999)==StepResult.MOVED && game.sprintLeft()==1,"Sprint last millisecond");
        Cell head=game.getSnake().get(0);
        check(game.step(60000)==StepResult.TIME_UP && game.timeUp() && game.getSnake().get(0).equals(head),"End before next movement");
        check(game.step(90000)==StepResult.NONE && game.restore(game.serialize()) && game.timeUp(),"End once only");
        System.out.println("  PASS obstacle collisions and exact 60 s deadline");
    }
    private static void bonus() {
        SnakeEngine game=engine();
        String fixture="ARCADE1|24|24|GATES|PAUSED|3|60|2|RIGHT|13,12|12,12;11,12;10,12;9,12;8,12|500|-|0";
        for(int i=0;i<500;i++){
            check(game.restore(fixture),"Restore before third bite");
            game.resume();
            check(game.step(1000)==StepResult.ATE && game.bonusLeft()==8000,"Third bite spawns diamond");
            Cell b=game.getBonus();
            check(!game.getMode().wall(b.x,b.y) && !game.getSnake().contains(b) && !b.equals(game.getFood()),"Diamond placement");
        }
        game.advanceTime(4200); game.pause();
        String stored=game.serialize();
        game.advanceTime(500000);
        check(game.bonusLeft()==4800 && game.restore(stored) && game.bonusLeft()==4800,"Pause keeps diamond");
        game.resume();
        game.advanceTime(8999);
        check(game.getBonus()!=null,"Too early expiration");
        game.advanceTime(9000);
        check(game.getBonus()==null,"Expiry");
        String direct="ARCADE1|24|24|ISLANDS|PAUSED|3|90|3|RIGHT|15,12|12,12;11,12;10,12;9,12;8,12;7,12|500|13,12|2100";
        check(game.restore(direct),"Restore explicit bonus");
        game.resume();
        check(game.step(2099)==StepResult.BONUS && game.getScore()==180 && game.getBonuses()==1
                && game.getFood().equals(new Cell(15,12)) && game.getSnake().size()==7,"Triple score, single growth");
        check(game.restore(game.serialize()) && game.getScore()==180,"Saved bonus score");
        check(game.restore(direct),"Exact expiry fixture"); game.resume();
        check(game.step(2100)==StepResult.MOVED && game.getScore()==90,"No points on expired diamond");
        String before=game.serialize();
        for(String broken:new String[]{direct.replace("13,12","15,12"),direct.replace("13,12","4,4"),
                direct.replace("13,12","12,12"),direct.replace("15,12","17,17"),direct.replace("2100","10000"),
                direct.replace("90|3","180|3"),direct.replace("ISLANDS","WRAP"),direct.replace("500|","-2|")})
            check(!game.restore(broken) && before.equals(game.serialize()),"Invalid arcade save accepted");
        check(game.restore(fixture.replace("ARCADE1","SNAKE1").replace("GATES","CLASSIC").replace("|500|-|0","")),"Classic compatibility");
        game.resume();
        check(game.step(80000)==StepResult.ATE && game.getBonus()==null && game.getScore()==90
                && game.serialize().startsWith("SNAKE1|"),"Classic scoring unchanged");
        System.out.println("  PASS triple scoring, active-time expiry, invalid saves and classic compatibility");
    }
    private static void stats() {
        ArcadeStats stats=new ArcadeStats();
        GameHistory history=new GameHistory();
        for(int i=0;i<25;i++){
            Mode mode=i==0?Mode.SPRINT:i==1?Mode.GATES:i==2?Mode.MAZE:i==3?Mode.ISLANDS:Mode.WRAP;
            GameHistory.Entry e=new GameHistory.Entry(history.allocateSessionId(),4000+i,mode,5,
                    i==0?700:600,12,15,i==0?60000:5000,0,false,true,true);
            history.add(e);stats.add(e);stats.add(e);
        }
        stats.abandon(400);
        check(stats.sprints()==1 && stats.bonuses()==1, "Sprint and diamond totals retained");
        Achievements a = Achievements.restore(null, history, stats);
        for (String id : new String[]{"BITE","GEM","TAIL","GAMES","FIVE_HUNDRED","SPRINT","EXPLORER","HUNGRY"}) {
            check((a.earned() & Achievements.Badge.valueOf(id).bit()) != 0, "Original award lost: " + id);
        }
        check(stats.totalTime(history,600)==181000,"Active time plus abandoned and unfinished");
        check(stats.serialize().equals(ArcadeStats.restore(stats.serialize(),history).serialize()),"Stats persisted");
        history.add(new GameHistory.Entry(26,5555,Mode.MAZE,3,180,4,7,3200,0,false,true,true));
        check(history.restore(history.serialize()) && history.filter(Mode.MAZE,3).get(0).bonuses()==1,"History validates bonus");
        System.out.println("  PASS permanent achievements and stats beyond 20 results");
    }
    private static void backups() throws IOException {
        Map<String,Object> input=new HashMap<>();
        input.put("session_v1","private");input.put("history_v1","private");
        input.put("mode","GATES");input.put("language","en");input.put("pattern",2);
        input.put("sound",false);input.put("skin",1);input.put("theme","ice");
        for (Mode mode:Mode.values()) for(int i=1;i<=9;i++) input.put("best_"+mode.name()+"_"+i,i*30);
        byte[] file=Backup.encode(input);
        Map<String,Object> out=Backup.read(new ByteArrayInputStream(file));
        check(!out.containsKey("session_v1") && !out.containsKey("history_v1"),"Excluded data leaked");
        input.remove("session_v1");input.remove("history_v1");
        for (String key:input.keySet()) check(input.get(key).equals(out.get(key)),"Missing "+key);
        check(java.util.Arrays.equals(Backup.encode(out),file),"Deterministic backup");
        for(int i=0;i<file.length;i+=7) {
            byte[] damaged=file.clone(); damaged[i]^=7;
            try { Backup.decode(damaged); throw new AssertionError("Corruption accepted"); }
            catch(IllegalArgumentException expected) { checks++; }
        }
        for(String key:new String[]{"skin","theme","language","mode","level","sound_volume","sound","best_GATES_4"}){
            Map<String,Object> bad=new HashMap<>(input);
            bad.put(key,999999);
            try { Backup.decode(Backup.encode(bad)); throw new AssertionError("Invalid setting accepted "+key); }
            catch(IllegalArgumentException expected) { checks++; }
        }
        try { Backup.read(new ByteArrayInputStream(new byte[16385])); throw new AssertionError("Oversized input"); }
        catch(IOException expected) { checks++; }
        System.out.println("  PASS backup round trip, 54 records, damaged, oversized and invalid data");
    }
    public static void main(String[] args) throws Exception {
        maps(); collisions(); bonus(); stats(); backups();
        System.out.println("PASS arcade: 5 suites; "+checks+" assertions.");
    }
}
