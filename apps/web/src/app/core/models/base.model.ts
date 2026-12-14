/** Common identity and audit timestamp fields shared by persisted frontend models. */
export interface BaseModel {
  id: string;
  createdAt: Date;
  updatedAt: Date;
}
