import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.GridLayout;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;

public class Execute {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> createAndShowGUI());
    }

    /**
     * Creates and shows the GUI for the application parameters.
     * The parameters are the Twitter account ID, the option to download Twitter pages, the option to consider followers as fans, the top x most mentioned accounts, the root node name, and the option to show edges.
     */
    private static void createAndShowGUI() {
        JFrame frame = new JFrame("Application Parameters");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 500);
        frame.setLayout(new GridLayout(7, 3));

        // Text field for the number of robots agents
        JLabel robotsLabel = new JLabel("Number of Robots Agents :");
        JTextField robotsField = new JTextField("8");
        frame.add(robotsLabel);
        frame.add(robotsField);
        frame.add(new JLabel(""));

        // Text field for the number of skills
        JLabel skillsLabel = new JLabel("Number of skills :");
        JTextField skillsField = new JTextField("4");
        frame.add(skillsLabel);
        frame.add(skillsField);
        frame.add(new JLabel(""));

        // Text field for the number of skills mastered
        JLabel skillsMasteredLabel = new JLabel("Number of skills mastered :");
        JTextField skillsMasteredField = new JTextField("2");
        frame.add(skillsMasteredLabel);
        frame.add(skillsMasteredField);
        frame.add(new JLabel(""));

        // Text field for lambda1
        JLabel lambda1Label = new JLabel("lambda 1 :");
        JTextField lambda1Field = new JTextField("6");
        frame.add(lambda1Label);
        frame.add(lambda1Field);
        frame.add(new JLabel(""));

        // Text field for lambda2
        JLabel lambda2Label = new JLabel("lambda 2 :");
        JTextField lambda2Field = new JTextField("8");
        frame.add(lambda2Label);
        frame.add(lambda2Field);
        frame.add(new JLabel(""));

        // Text field for lambda3
        JLabel lambda3Label = new JLabel("lambda 3 :");
        JTextField lambda3Field = new JTextField("2");
        frame.add(lambda3Label);
        frame.add(lambda3Field);
        frame.add(new JLabel(""));

        // Button to launch the application
        JButton runButton = new JButton("Launch Application");
        frame.add(new JLabel(""));
        frame.add(runButton);
        frame.add(new JLabel(""));

        // Action listener for the run button
        runButton.addActionListener(e -> {
            int robots = Integer.parseInt(robotsField.getText());
            int skills = Integer.parseInt(skillsField.getText());
            int skillsMastered = Integer.parseInt(skillsMasteredField.getText());
            int lambda1 = Integer.parseInt(lambda1Field.getText());
            int lambda2 = Integer.parseInt(lambda2Field.getText());
            int lambda3 = Integer.parseInt(lambda3Field.getText());
            if ((robots * skillsMastered < skills) || (lambda2 <= lambda1) || (lambda3 < 1) || (skills < 1)) {
                System.err.println("Invalid parameters.");
                return;
            }
            SwingUtilities.invokeLater(() -> {
                Runtime runtime = Runtime.instance();
                Profile profile = new ProfileImpl();
                profile.setParameter(Profile.GUI, "true");
                AgentContainer container = runtime.createMainContainer(profile);
                try {
                    AgentController workshop = container.createNewAgent("Workshop", "Agents.Workshop", new Object[] { skills, lambda1, lambda2 });
                    workshop.start();
                    for (int i = 1; i <= Math.ceil(robots/5d); i++) {
                        AgentController manager = container.createNewAgent("Manager" + i, "Agents.Manager", new Object[] { i });
                        manager.start();
                    }
                    for (int i = 1; i <= robots; i++) {
                        AgentController robot = container.createNewAgent("Robot" + i, "Agents.Robot", new Object[] { i, skills, skillsMastered, lambda3 });
                        robot.start();
                    }
                } catch (Exception ex) {
                    System.err.println("An error occurred while executing the application.");
                }
            });
        });
        frame.setVisible(true);
    }
}