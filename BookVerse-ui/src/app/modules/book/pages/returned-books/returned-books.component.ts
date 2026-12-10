import {Component, OnInit} from '@angular/core';
import {NavigationComponent} from "../../components/navigation/navigation.component";
import {DatePipe, NgForOf, NgIf} from "@angular/common";
import {RatingComponent} from "../../components/rating/rating.component";
import {PageResponseBorrowedBooksResponse} from "../../../../services/models/page-response-borrowed-books-response";
import {BorrowedBooksResponse} from "../../../../services/models/borrowed-books-response";
import {BookService} from "../../../../services/services/book.service";

@Component({
  selector: 'app-returned-books',
  standalone: true,
  imports: [
    NavigationComponent,
    NgForOf,
    DatePipe,
    NgIf,
    RatingComponent
  ],
  templateUrl: './returned-books.component.html',
  styleUrl: './returned-books.component.scss'
})
export class ReturnedBooksComponent implements OnInit {
  returnedBooks: PageResponseBorrowedBooksResponse = {}
  page = 0
  size = 10
  selectedBook: BorrowedBooksResponse | undefined = undefined;
  message: string = '';
  level: string = 'success'

  constructor(
    private bookService: BookService,
  ) {
  }

  ngOnInit(): void {
    this.findReturnedBooks()
  }

  goToPage(page: number) {
    this.page = page
    this.findReturnedBooks()
  }

  private findReturnedBooks() {
    this.bookService.findAllReturnedBooks({
      page: this.page,
      size: this.size
    }).subscribe({
      next: (resp) => {
        this.returnedBooks = resp
      }
    })
  }

  approveBookReturn(book: BorrowedBooksResponse) {
    if (!book.returned) {
      this.level='error'
      this.message='the book is not yet returned'
      return;
    }
    this.bookService.approveReturnBorrowBook({
      "book-id": book.id as number
    }).subscribe({
      next: () => {
        this.level = 'success'
        this.message = 'Book return approved'
        this.findReturnedBooks()
      }
    })
  }
}
