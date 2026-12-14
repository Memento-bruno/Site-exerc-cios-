/** Equipamentos da academia do condomínio do Bruno (lista enviada por ele em 14/12/2026). */
export interface CondoGroup {
  title: string;
  items: string[];
}

export const CONDO_GYM: CondoGroup[] = [
  {
    title: 'Cardio',
    items: [
      'Esteira',
      'Bicicleta ergométrica',
      'Bicicleta horizontal',
      'Bike de spinning',
      'Elíptico',
    ],
  },
  {
    title: 'Pesos livres',
    items: [
      'Halteres',
      'Anilhas',
      'Barra olímpica',
      'Barra reta curta',
      'Banco reto',
      'Banco regulável',
      'Banco Scott',
      'Rack ou gaiola de agachamento',
      'Suporte de supino',
    ],
  },
  {
    title: 'Máquinas de pernas',
    items: [
      'Leg press 45°',
      'Cadeira extensora',
      'Mesa flexora',
      'Cadeira flexora',
      'Cadeira adutora',
      'Cadeira abdutora',
      'Flexora em pé',
      'Panturrilha sentado',
      'Máquina de glúteo',
      'Smith',
    ],
  },
  {
    title: 'Máquinas de tronco e braços',
    items: [
      'Crossover',
      'Puxador alto',
      'Remada baixa',
      'Peck deck',
      'Voador inverso',
      'Paralela de abdominal',
      'Puxador e remada conjugados',
      'Polia única regulável',
      'Polia baixa',
      'Torre de paralelas e barra',
    ],
  },
  { title: 'Peso corporal e funcional', items: ['Espaldar'] },
  { title: 'Acessórios e mobilidade', items: ['Bola suíça', 'Puxadores de polia'] },
  { title: 'Quadras', items: ['Basquete', 'Futebol'] },
];
