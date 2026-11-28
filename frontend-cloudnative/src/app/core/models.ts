// Tipos de las respuestas de los tres microservicios

export interface Plan {
  id: number;
  nombre: string;
  tipoServidor: string;
  ram: number;
  slots: number;
  precio: number;
  disponible: boolean;
  stock: number;
}

export type PlanRequest = Omit<Plan, 'id'>;

export interface Pedido {
  id: number;
  clienteEmail: string;
  producto: string;
  cantidad: number;
  estado: string;
  fechaCreacion: string;
}

export interface PlanLocal {
  planId: number;
  nombre: string;
  tipoServidor: string;
  disponible: boolean;
  stock: number;
  precio: number;
  fechaActualizacion: string;
}

export interface Ticket {
  id: number;
  clienteEmail: string;
  asunto: string;
  mensaje: string;
  estado: string;
  prioridad: 'ALTA' | 'MEDIA' | 'BAJA' | null;
  fechaCreacion: string;
}

export interface Notificacion {
  id: number;
  pedidoId: number;
  clienteEmail: string;
  mensaje: string;
  fechaCreacion: string;
}

export interface Auditoria {
  id: number;
  accion: 'creado' | 'actualizado' | 'eliminado';
  planId: number;
  nombrePlan: string;
  usuario: string;
  fecha: string;
}

export interface EstadisticaPlan {
  producto: string;
  totalPedidos: number;
  unidadesVendidas: number;
  ultimoPedido: string;
}

export interface EstadisticaCliente {
  clienteEmail: string;
  totalPedidos: number;
  unidadesCompradas: number;
  ultimoProducto: string;
  ultimoPedido: string;
}

export interface TopicResumen {
  nombre: string;
  particiones: number;
  replicas: number;
}

export interface GrupoResumen {
  grupoId: string;
  estado: string;
}

export interface LagParticion {
  topic: string;
  particion: number;
  offsetConfirmado: number | null;
  ultimoOffset: number;
  lag: number | null;
}

export interface GrupoDetalle {
  grupoId: string;
  estado: string;
  asignador: string;
  coordinador: number;
  miembros: { clienteId: string; host: string; particiones: string[] }[];
  lag: LagParticion[];
  lagTotal: number;
}

export interface ColaInfo {
  nombre: string;
  mensajes: number;
  consumidores: number;
}
