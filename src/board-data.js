// Visual board geometry is expressed in source-image pixels (947 × 948).
// These identifiers describe positions only; they do not define gameplay order.
window.STAMonopolyBoardSpaces = [
  { id: "corner-nw", label: "SPEAK TIME", edges: [0, 0, 127, 127] },
  { id: "corner-ne", label: "GO", edges: [820, 0, 947, 127] },
  { id: "corner-se", label: "GO", edges: [820, 820, 947, 948] },
  { id: "corner-sw", label: "Just Visiting", edges: [0, 820, 127, 948] },

  { id: "north-01", label: "Candyland: The Reckoning", edges: [127, 0, 204, 127], card: "repository12.png" },
  { id: "north-02", label: "RENO", edges: [204, 0, 281, 127] },
  { id: "north-03", label: "Sound Breaker", edges: [281, 0, 358, 127], card: "repository13.png" },
  { id: "north-04", label: "Dark Candyland", edges: [358, 0, 435, 127], card: "repository14.png" },
  { id: "north-05", label: "SPRINT THREE", edges: [435, 0, 512, 127], card: "sprint3.png" },
  { id: "north-06", label: "SKAM RPG", edges: [512, 0, 589, 127], card: "repository15.png" },
  { id: "north-07", label: "Chicken Land", edges: [589, 0, 666, 127], card: "repository16.png" },
  { id: "north-08", label: "VISUAL STUDIO CODE", edges: [666, 0, 743, 127], card: "vscode.png" },
  { id: "north-09", label: "Pizza Clicker", edges: [743, 0, 820, 127], card: "repository17.png" },

  { id: "east-01", label: "President Clicker", edges: [820, 127, 947, 204], card: "repository18.png" },
  { id: "east-02", label: "Monopoly Clicker", edges: [820, 204, 947, 281], card: "repository19.png" },
  { id: "east-03", label: "BUSTAMANTE", edges: [820, 281, 947, 358] },
  { id: "east-04", label: "AI Pizza Adventure", edges: [820, 358, 947, 435], card: "repository20.png" },
  { id: "east-05", label: "SPRINT FOUR", edges: [820, 435, 947, 512], card: "sprint4.png" },
  { id: "east-06", label: "RENO", edges: [820, 512, 947, 589] },
  { id: "east-07", label: "Oregon Trail Clicker", edges: [820, 589, 947, 666], card: "repository21.png" },
  { id: "east-08", label: "FRANKLIN TIX", edges: [820, 666, 947, 743] },
  { id: "east-09", label: "Random Tuesday", edges: [820, 743, 947, 820], card: "repository22.png" },

  { id: "south-01", label: "Coffee Clicker w/ Friends", edges: [743, 820, 820, 948], card: "repository1.png" },
  { id: "south-02", label: "BUSTAMANTE", edges: [666, 820, 743, 948] },
  { id: "south-03", label: "Stock Image Coffee Clicker", edges: [589, 820, 666, 948], card: "repository2.png" },
  { id: "south-04", label: "SYN-TAX", edges: [512, 820, 589, 948] },
  { id: "south-05", label: "SPRINT ONE", edges: [435, 820, 512, 948], card: "sprint1.png" },
  { id: "south-06", label: "Rebooted Coffee Clicker", edges: [358, 820, 435, 948], card: "repository3.png" },
  { id: "south-07", label: "RENO", edges: [281, 820, 358, 948] },
  { id: "south-08", label: "Kivy Clicker", edges: [204, 820, 281, 948], card: "repository4.png" },
  { id: "south-09", label: "Coffee Clicker Reloaded", edges: [127, 820, 204, 948], card: "repository5.png" },

  { id: "west-01", label: "Carnivore Candyland", edges: [0, 127, 127, 204], card: "repository11.png" },
  { id: "west-02", label: "Kiddie Crawler", edges: [0, 204, 127, 281], card: "repository10.png" },
  { id: "west-03", label: "BUSTAMANTE", edges: [0, 281, 127, 358] },
  { id: "west-04", label: "Duck Clicker", edges: [0, 358, 127, 435], card: "repository9.png" },
  { id: "west-05", label: "SPRINT TWO", edges: [0, 435, 127, 512], card: "sprint2.png" },
  { id: "west-06", label: "Injury History App", edges: [0, 512, 127, 589], card: "repository8.png" },
  { id: "west-07", label: "Thought Clicker", edges: [0, 589, 127, 666], card: "repository7.png" },
  { id: "west-08", label: "Github Desktop", edges: [0, 666, 127, 743], card: "github.png" },
  { id: "west-09", label: "Josh's Coffee Shop", edges: [0, 743, 127, 820], card: "repository6.png" }
];
