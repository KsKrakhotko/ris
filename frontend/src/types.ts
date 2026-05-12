export type RoleName = 'ADMIN' | 'ORGANIZER' | 'PARTICIPANT'

export type FestivalStatus = 'DRAFT' | 'PUBLISHED' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED'

export type ApplicationStatus = 'PENDING' | 'APPROVED' | 'REJECTED'

export interface UserProfile {
  id: number
  email: string
  firstName: string
  lastName: string
  roles: RoleName[]
}

export interface Festival {
  id: number
  name: string
  description: string | null
  location: string
  startDate: string
  endDate: string
  status: FestivalStatus
  organizerId: number
  viewCount: number
  createdAt: string
}

/** Метаданные страницы Spring Data PagedModel (режим VIA_DTO). */
export interface PageMetadata {
  size: number
  number: number
  totalElements: number
  totalPages: number
}

/** Стабильная обёртка над Page в JSON (content + page). */
export interface PagedModel<T> {
  content: T[]
  page: PageMetadata
}

/** @deprecated Используйте PagedModel — оставлено для совместимости импортов. */
export type PageResponse<T> = PagedModel<T>

export interface FestivalApplication {
  id: number
  festivalId: number
  festivalName: string
  userId: number
  userEmail: string
  status: ApplicationStatus
  message: string | null
  createdAt: string
}

export interface ProgramItem {
  id: number
  festivalId: number
  title: string
  description: string | null
  startsAt: string
  endsAt: string
  venue: string
  capacity: number
  registeredCount: number
  favorite: boolean
  spotWaitRequested: boolean
  registeredByMe: boolean
}

export interface SiteInfo {
  supportEmail: string
  supportPhone: string
  officeHours: string
  officeAddress: string
  mapEmbedUrl: string
  instagramUrl: string
  telegramUrl: string
}

export interface ReviewItem {
  id: number
  authorDisplay: string
  stars: number
  comment: string
  createdAt: string
}

export interface ReviewListResponse {
  reviews: ReviewItem[]
  averageStars: number
  totalReviews: number
}

export interface FestivalStats {
  pendingApplications: number
  approvedApplications: number
  rejectedApplications: number
  totalProgramRegistrations: number
  programItemCount: number
}

export interface AdminStats {
  totalUsers: number
  totalFestivals: number
  draftFestivals: number
  publishedFestivals: number
  activeFestivals: number
  completedFestivals: number
  cancelledFestivals: number
  totalApplications: number
  pendingApplications: number
  approvedApplications: number
  rejectedApplications: number
  totalProgramItems: number
  totalProgramRegistrations: number
  totalReviews: number
}
