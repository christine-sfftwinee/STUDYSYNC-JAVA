import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;


public class StudySync {
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a");
    static final String USERS_FILE = "users.dat";

    static final Color DEFAULT_BG = Color.decode("#f0f0f0");

    static class Task implements Serializable {
        String type, subject, title, priority;
        LocalDateTime dateTime;
        Task(String type, String subject, String title, LocalDateTime dateTime, String priority) {
            this.type = type; this.subject = subject; this.title = title;
            this.dateTime = dateTime; this.priority = priority;
        }
    }

    static class Note implements Serializable {
        String text;
        LocalDateTime time;
        Note(String text, LocalDateTime time) { this.text = text; this.time = time; }
    }

    static class UserData implements Serializable {
        ArrayList<Task> tasks = new ArrayList<>();
        ArrayList<String> subjects = new ArrayList<>(Arrays.asList("GEN 001", "GEN 002", "MAT 152", "ITE 260", "ITE 366"));
        ArrayList<Note> notes = new ArrayList<>();
        String theme = "Default";
    }

    static final LinkedHashMap<String, Color[]> THEMES = new LinkedHashMap<>();
    static {
        THEMES.put("Default", new Color[]{Color.decode("#f0f0f0"), Color.decode("#4a90e2"), Color.decode("#333333")});
        THEMES.put("Red", new Color[]{Color.decode("#f37676"), Color.decode("#aa1212"), Color.decode("#830e18")});
        THEMES.put("Green", new Color[]{Color.decode("#e8f5e8"), Color.decode("#4caf50"), Color.decode("#2e7d32")});
        THEMES.put("Yellow", new Color[]{Color.decode("#faf2d0"), Color.decode("#f7e973"), Color.decode("#838b07")});
        THEMES.put("Blue", new Color[]{Color.decode("#cedfff"), Color.decode("#2ba2e7"), Color.decode("#1361a1")});
        THEMES.put("Purple", new Color[]{Color.decode("#f3e5f5"), Color.decode("#9c27b0"), Color.decode("#4a148c")});
        THEMES.put("Pink", new Color[]{Color.decode("#ffc4f0"), Color.decode("#ff75c3"), Color.decode("#8c146c")});
    }

    static final String[][] QUOTES = {
        {"He gives strength to the weary and increases the power of the weak.", "ISAIAH 40:29"},
        {"God is our refuge and strength, an ever-present help in trouble.", "PSALM 46:1"},
        {"Success is not final, failure is not fatal: it is the courage to continue that counts.", "Winston Churchill"},
        {"It always seems impossible until it's done.", "Nelson Mandela"},
        {"Start where you are. Use what you have. Do what you can.", "Arthur Ashe"},
        {"The future depends on what you do today.", "Mahatma Gandhi"},
        {"Do something today that your future self will thank you for.", "Unknown"},
        {"Small progress is still progress.", "Unknown"},
        {"One step at a time is good walking.", "Chinese Proverb"},
        {"You don't have to be great to start, but you have to start to be great.", "Zig Ziglar"}
    };

    static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new RuntimeException(e); }
    }

    static Map<String, String> loadUsers() {
        File f = new File(USERS_FILE);
        if (!f.exists()) return new HashMap<>();
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) {
            Object o = in.readObject();
            if (o instanceof Map map) return (Map<String, String>) map;
        } catch (Exception ignored) {}
        return new HashMap<>();
    }

    static void saveUsers(Map<String, String> users) {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(USERS_FILE))) {
            out.writeObject(users);
        } catch (IOException e) { JOptionPane.showMessageDialog(null, "Failed to save users: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE); }
    }

    static UserData loadData(String username) {
        Path path = Paths.get("data_" + safeFileName(username) + ".dat");
        if (!Files.exists(path)) return new UserData();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(path))) {
            Object o = in.readObject();
            if (o instanceof UserData data) return data;
        } catch (Exception ignored) {}
        return new UserData();
    }

    static void saveData(String username, UserData data) {
        Path path = Paths.get("data_" + safeFileName(username) + ".dat");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(path))) {
            out.writeObject(data);
        } catch (IOException e) { System.err.println("Failed to save data: " + e.getMessage()); }
    }

    static String safeFileName(String s) { return s.replaceAll("[^a-zA-Z0-9._-]", "_"); }

    static final class LoginFrame extends JFrame {
        final Map<String, String> users = loadUsers();
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();

        LoginFrame() {
            setTitle("StudySync Login");
            setSize(360, 250);
            setLocationRelativeTo(null);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            getContentPane().setBackground(DEFAULT_BG);
            build();
        }

        void build() {
            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBackground(DEFAULT_BG);
            panel.setBorder(new EmptyBorder(20, 20, 20, 20));
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(5,5,5,5); g.fill = GridBagConstraints.HORIZONTAL;

            g.gridx=0; g.gridy=0; panel.add(new JLabel("Username:"), g);
            g.gridx=1; panel.add(username, g);
            g.gridx=0; g.gridy=1; panel.add(new JLabel("Password:"), g);
            g.gridx=1; panel.add(password, g);

            JButton login = new JButton("Login");
            JButton register = new JButton("Register");
            g.gridx=0; g.gridy=2; g.gridwidth=2; panel.add(login, g);
            g.gridy=3; panel.add(register, g);
            add(panel);

            login.addActionListener(e -> doLogin());
            register.addActionListener(e -> showRegister());
            getRootPane().setDefaultButton(login);
        }

        void doLogin() {
            String u = username.getText().trim();
            String p = hashPassword(new String(password.getPassword()));
            if (u.isEmpty()) { JOptionPane.showMessageDialog(this, "Please enter a username.", "Login", JOptionPane.WARNING_MESSAGE); return; }
            if (users.containsKey(u) && users.get(u).equals(p)) {
                JOptionPane.showMessageDialog(this, "Welcome, " + u + "!", "Login", JOptionPane.INFORMATION_MESSAGE);
                setVisible(false);
                new PlannerFrame(u, this).setVisible(true);
            } else JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login", JOptionPane.ERROR_MESSAGE);
        }

        void showRegister() {
            JTextField u = new JTextField();
            JPasswordField p = new JPasswordField();
            JPanel panel = new JPanel(new GridLayout(2,2,5,5));
            panel.add(new JLabel("Username:")); panel.add(u);
            panel.add(new JLabel("Password:")); panel.add(p);
            int result = JOptionPane.showConfirmDialog(this, panel, "Register", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;
            String user = u.getText().trim(); String pass = new String(p.getPassword());
            if (user.isEmpty() || pass.isEmpty()) { JOptionPane.showMessageDialog(this, "Please enter username and password.", "Register", JOptionPane.WARNING_MESSAGE); return; }
            if (pass.length() < 6) { JOptionPane.showMessageDialog(this, "Password must be at least 6 characters long.", "Register", JOptionPane.WARNING_MESSAGE); return; }
            if (pass.length() > 16) { JOptionPane.showMessageDialog(this, "Password must not exceed 16 characters!", "Register", JOptionPane.WARNING_MESSAGE); return; }
            if (users.containsKey(user)) { JOptionPane.showMessageDialog(this, "Username already exists.", "Register", JOptionPane.ERROR_MESSAGE); return; }
            users.put(user, hashPassword(pass)); saveUsers(users);
            JOptionPane.showMessageDialog(this, "Registration successful!", "Register", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    static final class PlannerFrame extends JFrame {
        final String username;
        final LoginFrame loginFrame;
        final UserData data;
        final ArrayList<JComponent> themed = new ArrayList<>();
        final JTextField titleField = new JTextField();
        final JTextField dateField = new JTextField(LocalDate.now().format(DATE));
        final JTextField timeField = new JTextField("09:00");
        final JComboBox<String> ampm = new JComboBox<>(new String[]{"AM", "PM"});
        final JComboBox<String> typeBox = new JComboBox<>(new String[]{"Assignment", "Exam", "Class", "Study Session"});
        final JComboBox<String> subjectBox = new JComboBox<>();
        final JComboBox<String> priorityBox = new JComboBox<>(new String[]{"Low", "Medium", "High"});
        final JTextField searchField = new JTextField();
        final JComboBox<String> priorityFilter = new JComboBox<>(new String[]{"All", "High", "Medium", "Low"});
        final DefaultTableModel taskModel = new DefaultTableModel(new Object[]{"Priority","Date","Time","Type","Subject","Title"},0) { @Override public boolean isCellEditable(int r,int c){return false;} };
        final JTable taskTable = new JTable(taskModel);
        final DefaultTableModel noteModel = new DefaultTableModel(new Object[]{"Date","Time","Note"},0) { @Override public boolean isCellEditable(int r,int c){return false;} };
        final JTable noteTable = new JTable(noteModel);
        final JPanel calendarPanel = new JPanel(new GridLayout(0,7,2,2));
        final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
        final JLabel quoteLabel = new JLabel("", SwingConstants.CENTER);
        final JLabel authorLabel = new JLabel("", SwingConstants.CENTER);
        final JComboBox<String> themeBox = new JComboBox<>(THEMES.keySet().toArray(String[]::new));
        YearMonth currentMonth = YearMonth.now();
        int quoteIndex;
        javax.swing.Timer reminderTimer;

        PlannerFrame(String username, LoginFrame loginFrame) {
            this.username=username; this.loginFrame=loginFrame; this.data=loadData(username);
            setTitle("StudySync - " + username); setSize(1200,800); setLocationRelativeTo(null);
            setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            setIconImage(new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB));
            addWindowListener(new WindowAdapter(){
                @Override
                public void windowClosing(WindowEvent e){ closePlanner(); }
            });
            reminderTimer = new javax.swing.Timer(60000, e -> checkReminders()); reminderTimer.start();
            buildUI(); applyTheme(); updateAll();
        }

        void buildUI() {
            JPanel main = new JPanel(new BorderLayout(10,10)); main.setBorder(new EmptyBorder(10,10,10,10)); themed.add(main);
            JLabel title = new JLabel("Study Planner: " + username, SwingConstants.CENTER); title.setFont(new Font("Arial",Font.BOLD,20)); themed.add(title); main.add(title,BorderLayout.NORTH);
            JPanel content = new JPanel(new GridLayout(1,2,10,0)); themed.add(content); main.add(content,BorderLayout.CENTER);
            content.add(buildTaskPanel()); content.add(buildRightPanel());
            add(main);
        }

        JPanel buildTaskPanel() {
            JPanel panel = new JPanel(new BorderLayout(5,5)); themed.add(panel);
            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); themed.add(top);
            top.add(new JLabel("Theme:")); top.add(themeBox); top.add(button("Manage Subjects", e->manageSubjects())); top.add(button("View Reminders", e->viewReminders()));
            themeBox.addActionListener(e -> { data.theme=(String)themeBox.getSelectedItem(); applyTheme(); save(); });
            panel.add(top,BorderLayout.NORTH);

            JPanel form = new JPanel(new GridBagLayout()); themed.add(form);
            String[] labels={"Type:","Subject:","Title:","Date (YYYY-MM-DD):","Time (HH:MM):","Priority:"};
            GridBagConstraints g=new GridBagConstraints(); g.insets=new Insets(2,4,2,4); g.fill=GridBagConstraints.HORIZONTAL;
            for(int i=0;i<labels.length;i++){g.gridx=0;g.gridy=i;form.add(new JLabel(labels[i]),g);}
            for(String s:data.subjects) subjectBox.addItem(s);
            g.gridx=1;g.gridy=0;form.add(typeBox,g); g.gridx=1;g.gridy=1;form.add(subjectBox,g); g.gridx=1;g.gridy=2;form.add(titleField,g); g.gridx=1;g.gridy=3;form.add(dateField,g);
            JPanel timePanel=new JPanel(new BorderLayout(4,0)); timePanel.add(timeField,BorderLayout.CENTER); timePanel.add(ampm,BorderLayout.EAST); g.gridx=1;g.gridy=4;form.add(timePanel,g);
            g.gridx=1;g.gridy=5;form.add(priorityBox,g); g.weightx=1; g.gridx=1; g.gridy=6; form.add(Box.createHorizontalGlue(),g);
            panel.add(form,BorderLayout.CENTER);

            JPanel bottom=new JPanel(new BorderLayout(5,5)); themed.add(bottom);
            JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT)); themed.add(actions);
            actions.add(button("Add Task",e->addTask())); actions.add(button("Edit Selected",e->editTask())); actions.add(button("Delete Selected",e->deleteTask()));
            actions.add(priorityFilter); actions.add(searchField); searchField.setPreferredSize(new Dimension(250,28));
            searchField.getDocument().addDocumentListener(new SimpleDocumentListener(){
                @Override public void update(){refreshTasks();}
            });
            priorityFilter.addActionListener(e->refreshTasks());
            bottom.add(actions,BorderLayout.NORTH);
            taskTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); taskTable.setRowHeight(24); taskTable.setAutoCreateRowSorter(false);
            taskTable.addMouseListener(new MouseAdapter(){
                @Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2)editTask();}
            });
            bottom.add(new JScrollPane(taskTable),BorderLayout.CENTER); panel.add(bottom,BorderLayout.SOUTH);
            return panel;
        }

        JPanel buildRightPanel() {
            JPanel right=new JPanel(new BorderLayout(5,5)); themed.add(right);
            JPanel upper=new JPanel(new BorderLayout(5,5)); themed.add(upper); right.add(upper,BorderLayout.NORTH);
            JPanel calBox=new JPanel(new BorderLayout(5,5)); themed.add(calBox); calBox.setBorder(BorderFactory.createTitledBorder("Calendar View"));
            JPanel nav=new JPanel(new BorderLayout()); themed.add(nav); JButton prev=button("<<",e->{currentMonth=currentMonth.minusMonths(1);updateCalendar();}); JButton next=button(">>",e->{currentMonth=currentMonth.plusMonths(1);updateCalendar();}); nav.add(prev,BorderLayout.WEST);nav.add(monthLabel,BorderLayout.CENTER);nav.add(next,BorderLayout.EAST);calBox.add(nav,BorderLayout.NORTH);calendarPanel.setBorder(new EmptyBorder(4,4,4,4));calBox.add(calendarPanel,BorderLayout.CENTER);
            upper.add(calBox,BorderLayout.CENTER);
            JPanel quoteBox=new JPanel(new BorderLayout(4,4)); themed.add(quoteBox); quoteBox.setBorder(BorderFactory.createTitledBorder("Daily Quote")); quoteLabel.setVerticalAlignment(SwingConstants.CENTER); quoteLabel.setPreferredSize(new Dimension(330,100)); authorLabel.setHorizontalAlignment(SwingConstants.CENTER); JButton another=button("Another Quote",e->cycleQuote()); quoteBox.add(quoteLabel,BorderLayout.CENTER);quoteBox.add(authorLabel,BorderLayout.SOUTH);quoteBox.add(another,BorderLayout.NORTH); upper.add(quoteBox,BorderLayout.EAST);
            JPanel notes=new JPanel(new BorderLayout(5,5)); themed.add(notes); notes.setBorder(BorderFactory.createTitledBorder("Quick Notes")); JPanel noteTop=new JPanel(new BorderLayout(5,5)); JTextField noteField=new JTextField(); JButton add=button("Add",e->addNote(noteField)); noteField.addActionListener(e->addNote(noteField)); noteTop.add(noteField,BorderLayout.CENTER);noteTop.add(add,BorderLayout.EAST);notes.add(noteTop,BorderLayout.NORTH);
            JPanel noteButtons=new JPanel(new FlowLayout(FlowLayout.LEFT)); JButton del=button("Delete Selected",e->deleteNote()); JButton clear=button("Clear All",e->clearNotes());noteButtons.add(del);noteButtons.add(clear);notes.add(noteButtons,BorderLayout.SOUTH);notes.add(new JScrollPane(noteTable),BorderLayout.CENTER); right.add(notes,BorderLayout.CENTER);
            return right;
        }

        JButton button(String text, ActionListener action){JButton b=new JButton(text);b.addActionListener(action);return b;}

        void addTask(){
            String title=titleField.getText().trim(); if(title.isEmpty()){warn("Please enter a title.","Add Task");return;}
            try{
                LocalDate d=LocalDate.parse(dateField.getText().trim(),DATE); String raw=timeField.getText().trim(); String[] p=raw.split(":"); if(p.length!=2)throw new Exception(); int h=Integer.parseInt(p[0]),m=Integer.parseInt(p[1]); if(h<1||h>12||m<0||m>59)throw new Exception(); String ap=(String)ampm.getSelectedItem(); if(ap.equals("AM")&&h==12)h=0;else if(ap.equals("PM")&&h<12)h+=12;
                LocalDateTime dt=LocalDateTime.of(d,LocalTime.of(h,m)); data.tasks.add(new Task((String)typeBox.getSelectedItem(),(String)subjectBox.getSelectedItem(),title,dt,(String)priorityBox.getSelectedItem()));save();clearTaskForm();updateAll();
            }catch(Exception ex){warn("Invalid date/time format.","Add Task");}
        }

        void editTask(){int row=taskTable.getSelectedRow(); if(row<0){warn("Select a task to edit.","Edit Task");return;} Task t=visibleTasks().get(row);String newTitle=JOptionPane.showInputDialog(this,"Title:",t.title);if(newTitle!=null&&!newTitle.trim().isEmpty()){t.title=newTitle.trim();save();refreshTasks();updateCalendar();}}
        void deleteTask(){int row=taskTable.getSelectedRow();if(row<0){warn("Select a task to delete.","Delete Task");return;}if(confirm("Delete selected task?","Delete Task")){data.tasks.remove(visibleTasks().get(row));save();updateAll();}}
        void clearTaskForm(){titleField.setText("");subjectBox.setSelectedItem("");dateField.setText(LocalDate.now().format(DATE));timeField.setText("09:00");priorityBox.setSelectedItem("Medium");ampm.setSelectedItem("AM");}

        ArrayList<Task> visibleTasks(){
            String q=searchField.getText().trim().toLowerCase();String pf=(String)priorityFilter.getSelectedItem();ArrayList<Task> list=new ArrayList<>();for(Task t:data.tasks){if(!pf.equals("All")&&!t.priority.equals(pf))continue;String hay=(t.title+" "+t.subject+" "+t.type+" "+t.priority+" "+t.dateTime.format(DATE)+" "+t.dateTime.format(TIME)).toLowerCase();if(q.isEmpty()||hay.contains(q))list.add(t);}list.sort(Comparator.comparingInt((Task t)->priorityRank(t.priority)).thenComparing(t->t.dateTime));return list;
        }
        int priorityRank(String p){return p.equals("High")?0:p.equals("Medium")?1:p.equals("Low")?2:3;}
        void refreshTasks(){taskModel.setRowCount(0);for(Task t:visibleTasks()){taskModel.addRow(new Object[]{t.priority,t.dateTime.format(DATE),t.dateTime.format(TIME),t.type,t.subject,t.title});}taskTable.setAutoCreateRowSorter(false);}

        void updateCalendar(){monthLabel.setText(currentMonth.getMonth().toString()+" "+currentMonth.getYear());calendarPanel.removeAll();String[] days={"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};Color[] theme=THEMES.get(data.theme);for(String day:days){JLabel l=new JLabel(day,SwingConstants.CENTER);l.setFont(l.getFont().deriveFont(Font.BOLD));l.setForeground(theme[1]);calendarPanel.add(l);}LocalDate first=currentMonth.atDay(1);int offset=first.getDayOfWeek().getValue()-1;for(int i=0;i<offset;i++)calendarPanel.add(new JLabel(""));for(int d=1;d<=currentMonth.lengthOfMonth();d++){LocalDate date=currentMonth.atDay(d);JLabel l=new JLabel(String.valueOf(d),SwingConstants.CENTER);boolean today=date.equals(LocalDate.now());boolean has=data.tasks.stream().anyMatch(t->t.dateTime.toLocalDate().equals(date));l.setOpaque(true);l.setBackground(today?theme[1]:theme[0]);l.setForeground(today?Color.WHITE:theme[2]);l.setBorder(has?BorderFactory.createLineBorder(theme[1]):BorderFactory.createEmptyBorder(1,1,1,1));if(today||has)l.setFont(l.getFont().deriveFont(Font.BOLD));calendarPanel.add(l);}calendarPanel.revalidate();calendarPanel.repaint();}

        void addNote(JTextField field){String text=field.getText().trim();if(text.isEmpty())return;data.notes.add(new Note(text,LocalDateTime.now()));field.setText("");save();refreshNotes();}
        void deleteNote(){int row=noteTable.getSelectedRow();if(row<0){warn("Please select a note to delete.","Delete Note");return;}if(confirm("Delete selected note?","Delete Note")){data.notes.remove(row);save();refreshNotes();}}
        void clearNotes(){if(data.notes.isEmpty()){JOptionPane.showMessageDialog(this,"No notes to clear.","Clear Notes",JOptionPane.INFORMATION_MESSAGE);return;}if(confirm("Are you sure you want to delete all notes?","Clear All Notes")){data.notes.clear();save();refreshNotes();}}
        void refreshNotes(){noteModel.setRowCount(0);for(Note n:data.notes)noteModel.addRow(new Object[]{n.time.format(DATE),n.time.format(TIME),n.text});}

        void manageSubjects(){
            final JDialog dlg=new JDialog(this,"Manage Subjects",true);dlg.setSize(450,350);dlg.setLocationRelativeTo(this);JPanel p=new JPanel(new BorderLayout(5,5));p.setBorder(new EmptyBorder(10,10,10,10));DefaultListModel<String> model=new DefaultListModel<>();for(String s:data.subjects)model.addElement(s);JList<String> list=new JList<>(model);p.add(new JScrollPane(list),BorderLayout.CENTER);JPanel bottom=new JPanel(new BorderLayout(5,5));JTextField field=new JTextField();JButton add=button("Add",e->{String s=field.getText().trim();if(s.isEmpty()){warn("Please enter a subject name.","Add Subject");return;}if(data.subjects.contains(s)){warn("Subject already exists.","Add Subject");return;}if(data.subjects.size()>=10){warn("Maximum 10 subjects allowed.","Add Subject");return;}data.subjects.add(s);model.addElement(s);refreshSubjectBox();field.setText("");save();});JButton remove=button("Remove Selected",e->{int i=list.getSelectedIndex();if(i<0){warn("Select a subject to remove.","Remove Subject");return;}String s=data.subjects.get(i);if(confirm("Remove '"+s+"'?","Remove Subject")){data.subjects.remove(i);model.remove(i);refreshSubjectBox();save();}});bottom.add(field,BorderLayout.CENTER);bottom.add(add,BorderLayout.EAST);p.add(bottom,BorderLayout.NORTH);p.add(remove,BorderLayout.SOUTH);dlg.add(p);dlg.setVisible(true);
        }
        void refreshSubjectBox(){String selected=(String)subjectBox.getSelectedItem();subjectBox.removeAllItems();for(String s:data.subjects)subjectBox.addItem(s);if(selected!=null&&data.subjects.contains(selected))subjectBox.setSelectedItem(selected);}

        void viewReminders(){ArrayList<String> list=new ArrayList<>();LocalDateTime now=LocalDateTime.now();for(Task t:data.tasks)if(!t.dateTime.isBefore(now))list.add(t.dateTime.format(DATE)+" "+t.dateTime.format(TIME)+" - "+t.title);String msg=list.isEmpty()?"No upcoming reminders.":String.join("\n",list.subList(0,Math.min(20,list.size())));JTextArea area=new JTextArea(msg,12,45);area.setEditable(false);JOptionPane.showMessageDialog(this,new JScrollPane(area),"Reminders",JOptionPane.INFORMATION_MESSAGE);}
        void checkReminders(){LocalDateTime now=LocalDateTime.now();for(Task t:data.tasks){long sec=Duration.between(now,t.dateTime).getSeconds();if(sec>=0&&sec<=600){JOptionPane.showMessageDialog(this,"Upcoming: "+t.title+" at "+t.dateTime.format(DATE)+" "+t.dateTime.format(TIME),"Reminder",JOptionPane.INFORMATION_MESSAGE);}}}

        void updateQuote(){quoteIndex=(int)(LocalDate.now().toEpochDay()%QUOTES.length);if(quoteIndex<0)quoteIndex+=QUOTES.length;showQuote();}
        void showQuote(){quoteLabel.setText("<html><div style='text-align:center;width:300px'>\""+escapeHtml(QUOTES[quoteIndex][0])+"\"</div></html>");authorLabel.setText("— "+QUOTES[quoteIndex][1]);}
        void cycleQuote(){quoteIndex=(quoteIndex+1)%QUOTES.length;showQuote();}
        String escapeHtml(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}

        void applyTheme(){Color[] c=THEMES.getOrDefault(data.theme,THEMES.get("Default"));for(JComponent comp:themed){comp.setBackground(c[0]);if(comp instanceof JLabel label)label.setForeground(c[2]);}getContentPane().setBackground(c[0]);monthLabel.setForeground(c[1]);quoteLabel.setForeground(c[2]);authorLabel.setForeground(c[2]);if(!String.valueOf(themeBox.getSelectedItem()).equals(data.theme))themeBox.setSelectedItem(data.theme);updateCalendar();}
        void updateAll(){refreshTasks();refreshNotes();updateCalendar();updateQuote();refreshSubjectBox();}
        void save(){saveData(username,data);}
        void closePlanner(){save();if(reminderTimer!=null)reminderTimer.stop();dispose();loginFrame.setVisible(true);}
        void warn(String msg,String title){JOptionPane.showMessageDialog(this,msg,title,JOptionPane.WARNING_MESSAGE);}
        boolean confirm(String msg,String title){return JOptionPane.showConfirmDialog(this,msg,title,JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;}
    }

    interface SimpleDocumentListener extends javax.swing.event.DocumentListener { void update(); @Override default void insertUpdate(javax.swing.event.DocumentEvent e){update();} @Override default void removeUpdate(javax.swing.event.DocumentEvent e){update();} @Override default void changedUpdate(javax.swing.event.DocumentEvent e){update();} }

    public static void main(String[] args){SwingUtilities.invokeLater(()->new LoginFrame().setVisible(true));}
}
